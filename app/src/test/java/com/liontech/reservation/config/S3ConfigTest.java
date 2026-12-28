package com.liontech.reservation.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URL;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/** MinIO 서버 없이 설정값에 따라 접속 주소가 어떻게 달라지는지만 확인한다. */
class S3ConfigTest {

    private static final String[] COMMON = {
            "storage.s3.region=ap-northeast-2",
            "storage.s3.access-key=test-access",
            "storage.s3.secret-key=test-secret"
    };

    private ApplicationContextRunner runner(String... extra) {
        String[] all = new String[COMMON.length + extra.length];
        System.arraycopy(COMMON, 0, all, 0, COMMON.length);
        System.arraycopy(extra, 0, all, COMMON.length, extra.length);
        return new ApplicationContextRunner().withUserConfiguration(S3Config.class).withPropertyValues(all);
    }

    private URL presign(S3Presigner presigner) {
        return presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(60))
                .getObjectRequest(r -> r.bucket("lab-uploads").key("a.txt"))
                .build()).url();
    }

    @Test
    void localMinio_usesEndpointAndPathStyle() {
        runner("storage.s3.endpoint=http://localhost:9000", "storage.s3.path-style-access=true")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(S3Client.class).hasSingleBean(S3Presigner.class);
                    URL url = presign(ctx.getBean(S3Presigner.class));
                    assertThat(url.toString()).startsWith("http://localhost:9000/lab-uploads/a.txt?");
                    assertThat(url.getQuery()).contains("X-Amz-Expires=60");
                });
    }

    @Test
    void aws_blankEndpointUsesVirtualHostedStyle() {
        runner("storage.s3.endpoint=", "storage.s3.path-style-access=false")
                .run(ctx -> {
                    URL url = presign(ctx.getBean(S3Presigner.class));
                    assertThat(url.getHost()).isEqualTo("lab-uploads.s3.ap-northeast-2.amazonaws.com");
                });
    }
}
