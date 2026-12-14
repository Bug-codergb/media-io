package com.fileioserver.minio.dto;

import lombok.Data;

/** 合并请求 */
@Data
public class MultipartMergeRequest {
  private String bucket;
  private String fileMd5;
  private String fileName;
  private Integer totalChunks;
}