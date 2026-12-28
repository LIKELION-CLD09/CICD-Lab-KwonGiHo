package com.liontech.reservation.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * S3 호환 스토리지(로컬 MinIO / 실제 AWS S3) 클라이언트 설정.
 * 로컬에서는 endpoint + path-style, 운영(AWS)에서는 endpoint 비움 + virtual-hosted style 로
 * 설정값만 바꾸면 같은 코드가 그대로 동작한다.
 */
@Configuration
public class S3Config {

    @Value("${storage.s3.endpoint:}")
    private String endpoint;

    @Value("${storage.s3.region}")
    private String region;

    @Value("${storage.s3.access-key:}")
    private String accessKey;

    @Value("${storage.s3.secret-key:}")
    private String secretKey;

    @Value("${storage.s3.path-style-access:true}")
    private boolean pathStyleAccess;

    @Bean
    public S3Client s3Client() {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider())
                // MinIO는 버킷을 서브도메인(bucket.localhost)으로 부르면 DNS 오류가 나므로 경로 방식이 필요하다.
                .forcePathStyle(pathStyleAccess);
        if (hasEndpoint()) {
            builder.endpointOverride(URI.create(endpoint));
        }
        return builder.build();
    }

    /** Presigned URL(제한 시간 다운로드 링크) 발급용. S3Client와 같은 endpoint/방식을 써야 한다. */
    @Bean
    public S3Presigner s3Presigner() {
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider())
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(pathStyleAccess)
                        .build());
        if (hasEndpoint()) {
            builder.endpointOverride(URI.create(endpoint));
        }
        return builder.build();
    }

    private boolean hasEndpoint() {
        return endpoint != null && !endpoint.isBlank();
    }

    /** 키가 설정되어 있으면 정적 키(로컬 MinIO), 비어 있으면 AWS 기본 자격 증명 체인(IAM Role 등). */
    private AwsCredentialsProvider credentialsProvider() {
        if (accessKey == null || accessKey.isBlank()) {
            return DefaultCredentialsProvider.create();
        }
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }
}
