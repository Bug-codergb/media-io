package com.fileioserver.minio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.minio.MinioClient;
import io.minio.admin.MinioAdminClient;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

@Configuration
public class MinioConfig {

    @Bean
    public S3Client s3Client(MinioProperties props) {
        return S3Client.builder()
                // MinIO 的地址
                .endpointOverride(URI.create(props.getEndpoint()))
                // 访问凭证
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(props.getAccessKey(), props.getSecretKey())))
                // MinIO 不校验区域，随便填一个即可，us-east-1 是惯例
                .region(Region.US_EAST_1)
                // 关键：使用路径风格访问，否则 SDK 会拼成 http://桶名.localhost:9000，本地会解析失败
                .forcePathStyle(true)
                .build();
    }

    @Bean
    public MinioClient minioClient(MinioProperties props) {
        return MinioClient.builder()
                .endpoint(props.getEndpoint())
                .credentials(props.getAccessKey(), props.getSecretKey())
                .build();
    }

    @Bean
    public MinioAdminClient minioAdminClient(MinioProperties props) {
        return MinioAdminClient.builder()
                .endpoint(props.getEndpoint())
                .credentials(props.getAccessKey(), props.getSecretKey())
                .build();
    }
}