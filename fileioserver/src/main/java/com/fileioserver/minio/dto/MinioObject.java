package com.fileioserver.minio.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class MinioObject {
    private Long size;
    private String mimeType;
    private Instant lastModified;
    private String etag;
}
