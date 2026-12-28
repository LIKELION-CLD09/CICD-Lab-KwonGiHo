package com.liontech.reservation.storage;

import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import com.liontech.reservation.storage.FileStorageService.DownloadedFile;
import com.liontech.reservation.storage.FileStorageService.FileInfo;
import com.liontech.reservation.storage.FileStorageService.StoredFile;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 로그인한 사용자만 호출할 수 있다. (SecurityConfig의 anyRequest().authenticated()) */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final long MIN_PRESIGN_SECONDS = 1;
    private static final long MAX_PRESIGN_SECONDS = 3600;

    private final FileStorageService storageService;

    public FileController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping("/upload")
    public StoredFile upload(@RequestParam("file") MultipartFile file) {
        return storageService.upload(file);
    }

    @GetMapping
    public List<FileInfo> list() {
        return storageService.list();
    }

    @GetMapping("/{key}")
    public ResponseEntity<byte[]> download(@PathVariable String key) {
        DownloadedFile file = storageService.download(key);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(key, StandardCharsets.UTF_8).build().toString())
                .contentType(parseMediaType(file.contentType()))
                .body(file.bytes());
    }

    /** 제한 시간(기본 300초, 최대 3600초) 동안만 유효한 다운로드 URL을 발급한다. */
    @GetMapping("/{key}/presign")
    public Map<String, Object> presign(@PathVariable String key,
                                       @RequestParam(defaultValue = "300") long expiresInSeconds) {
        if (expiresInSeconds < MIN_PRESIGN_SECONDS || expiresInSeconds > MAX_PRESIGN_SECONDS) {
            throw new ApiException(ErrorCode.INVALID_INPUT,
                    "expiresInSeconds는 " + MIN_PRESIGN_SECONDS + "~" + MAX_PRESIGN_SECONDS + " 사이여야 합니다.");
        }
        String url = storageService.presignDownload(key, Duration.ofSeconds(expiresInSeconds));
        return Map.of("key", key, "expiresInSeconds", expiresInSeconds, "url", url);
    }

    @DeleteMapping("/{key}")
    public Map<String, String> delete(@PathVariable String key) {
        storageService.delete(key);
        return Map.of("deleted", key);
    }

    private MediaType parseMediaType(String contentType) {
        if (contentType == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
