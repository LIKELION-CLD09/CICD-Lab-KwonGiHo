package com.liontech.reservation.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.liontech.reservation.common.ApiException;
import com.liontech.reservation.common.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** MinIO 서버 없이 검증·키 생성·예외 변환 로직만 확인하는 단위 테스트. */
class FileStorageServiceTest {

    private S3Client s3;
    private FileStorageService service;

    @BeforeEach
    void setUp() {
        s3 = mock(S3Client.class);
        service = new FileStorageService(s3, mock(S3Presigner.class), "lab-uploads");
    }

    @Test
    void safeName_removesPathAndUnsafeCharacters() {
        assertThat(FileStorageService.safeName("../../etc/passwd")).isEqualTo("passwd");
        assertThat(FileStorageService.safeName("C:\\temp\\report.pdf")).isEqualTo("report.pdf");
        assertThat(FileStorageService.safeName("내 파일 (1).png")).matches("[A-Za-z0-9._-]+").endsWith(".png");
        assertThat(FileStorageService.safeName(null)).isEqualTo("file");
        assertThat(FileStorageService.safeName("  ")).isEqualTo("file");
    }

    @Test
    void upload_emptyFile_isRejectedWithoutCallingStorage() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> service.upload(empty))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(s3, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void upload_storesObjectWithUuidPrefixedSafeKey() {
        MockMultipartFile file = new MockMultipartFile("file", "내 문서.txt", "text/plain", "hello".getBytes());

        FileStorageService.StoredFile stored = service.upload(file);

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo("lab-uploads");
        assertThat(captor.getValue().contentType()).isEqualTo("text/plain");
        assertThat(captor.getValue().key()).isEqualTo(stored.key()).matches("[0-9a-f-]{36}-[A-Za-z0-9._-]+\\.txt");
        assertThat(stored.size()).isEqualTo(5);
    }

    @Test
    void delete_missingKey_isNotFoundAndNothingIsDeleted() {
        when(s3.headObject(any(HeadObjectRequest.class))).thenThrow(NoSuchKeyException.builder().build());

        assertThatThrownBy(() -> service.delete("missing.txt"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);
        verify(s3, never()).deleteObject(any(DeleteObjectRequest.class));
    }
}
