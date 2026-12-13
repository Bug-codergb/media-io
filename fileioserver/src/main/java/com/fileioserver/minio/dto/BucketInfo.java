package com.fileioserver.minio.dto;

import java.time.Instant;

import lombok.Data;
@Data
public class BucketInfo {
    private String name;           // 桶名
    private Instant creationDate;  // 创建时间
    private String access;         // 权限：public-read / private
    private Long objectCount;      // 对象数量（可能为 null）
    private Long sizeBytes;        // 占用字节数（可能为 null）

    public BucketInfo() {}

    public BucketInfo(String name, Instant creationDate) {
        this.name = name;
        this.creationDate = creationDate;
    }
}