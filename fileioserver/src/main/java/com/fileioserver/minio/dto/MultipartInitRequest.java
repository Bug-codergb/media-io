package com.fileioserver.minio.dto;

import lombok.Data;

/** 初始化分片上传请求 */
@Data
public class MultipartInitRequest {
  private String bucket; // 桶名
  private String fileName; // 原始文件名
  private String fileMd5; // 文件MD5（唯一标识）
  private Long fileSize; // 文件总大小
  private Integer chunkSize; // 分片大小，默认 10MB
}
