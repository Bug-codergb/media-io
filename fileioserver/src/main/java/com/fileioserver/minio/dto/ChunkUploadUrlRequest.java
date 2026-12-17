package com.fileioserver.minio.dto;

import lombok.Data;

/** 获取分片上传URL请求 */
@Data
public class ChunkUploadUrlRequest {
  private String bucket;
  private String fileMd5;
  private Integer chunkNumber; // 分片序号，从 0 开始
  private String fileName;
}