package com.fileioserver.minio.dto;

import lombok.Data;

@Data
public class MinioUserInfo {
  private String accessKey;
  private String secretKey;
}
