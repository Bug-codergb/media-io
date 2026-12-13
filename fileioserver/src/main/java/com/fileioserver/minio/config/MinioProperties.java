package com.fileioserver.minio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

@Component
@ConfigurationProperties(prefix = "minio")
@Data
public class MinioProperties {

    private String consoleUrl;
    private String endpoint;
    private String accessKey;
    private String secretKey;

}