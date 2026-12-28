package com.liontech.reservation.storage;

import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Slf4j
@Service
public class FileStorageService {

    private static final Pattern UNSAFE_CHARS = Pattern.compile("[^A-Za-z0-9._-]");
    private static final int MAX_NAME_LENGTH = 100;

    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucket;

    public FileStorageService(S3Client s3Client, S3Presigner presigner,
                              @Value("${storage.s3.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    public record StoredFile(String bucket, String key, long size) {
    }

    public record FileInfo(String key, long size, Instant lastModified) {
    }

    public record DownloadedFile(byte[] bytes, String contentType) {
    }

    public StoredFile upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_INPUT, "업로드할 파일이 비어 있습니다.");
        }
        // 같은 이름을 올려도 덮어쓰이지 않도록 UUID를 붙이고, 한글·공백 등은 키에서 안전한 문자로 바꾼다.
        String key = UUID.randomUUID() + "-" + safeName(file.getOriginalFilename());
        try (InputStream in = file.getInputStream()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(file.getContentType())
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(in, file.getSize()));
        } catch (IOException | SdkException e) {
            throw storageError("업로드", e);
        }
        return new StoredFile(bucket, key, file.getSize());
    }

    public List<FileInfo> list() {
        try {
            return s3Client.listObjectsV2(ListObjectsV2Request.builder().bucket(bucket).build())
                    .contents().stream()
                    .map(o -> new FileInfo(o.key(), o.size(), o.lastModified()))
                    .toList();
        } catch (SdkException e) {
            throw storageError("목록 조회", e);
        }
    }

    public DownloadedFile download(String key) {
        try {
            ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(key).build());
            return new DownloadedFile(object.asByteArray(), object.response().contentType());
        } catch (NoSuchKeyException e) {
            throw notFound(key);
        } catch (SdkException e) {
            throw storageError("다운로드", e);
        }
    }

    public void delete(String key) {
        requireExists(key);
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (SdkException e) {
            throw storageError("삭제", e);
        }
    }

    /** 일정 시간 동안만 유효한 다운로드 URL. 버킷은 비공개로 두고 이 URL로만 접근시킨다. */
    public String presignDownload(String key, Duration ttl) {
        requireExists(key);
        try {
            GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                    .signatureDuration(ttl)
                    .getObjectRequest(GetObjectRequest.builder().bucket(bucket).key(key).build())
                    .build();
            return presigner.presignGetObject(request).url().toString();
        } catch (SdkException e) {
            throw storageError("다운로드 URL 발급", e);
        }
    }

    private void requireExists(String key) {
        try {
            s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (NoSuchKeyException e) {
            throw notFound(key);
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                throw notFound(key);
            }
            throw storageError("조회", e);
        } catch (SdkException e) {
            throw storageError("조회", e);
        }
    }

    /** 원본 파일명에서 경로를 떼고, 영문·숫자·. _ - 외의 문자는 _ 로 바꾼다. */
    static String safeName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "file";
        }
        String name = originalFilename.substring(
                Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\')) + 1);
        name = UNSAFE_CHARS.matcher(name).replaceAll("_");
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(name.length() - MAX_NAME_LENGTH);
        }
        return name.isBlank() ? "file" : name;
    }

    private ApiException notFound(String key) {
        return new ApiException(ErrorCode.NOT_FOUND, "파일을 찾을 수 없습니다: " + key);
    }

    private ApiException storageError(String action, Exception e) {
        log.error("객체 스토리지 {} 실패 (bucket={})", action, bucket, e);
        return new ApiException(ErrorCode.INTERNAL_ERROR,
                "객체 스토리지 " + action + " 중 오류가 발생했습니다.");
    }
}
