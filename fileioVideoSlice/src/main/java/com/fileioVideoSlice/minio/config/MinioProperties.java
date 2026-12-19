package com.fileioVideoSlice.minio.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "minio")
@Data
public class MinioProperties {

    private String consoleUrl;
    private String endpoint;
    private String accessKey;
    private String secretKey;

}