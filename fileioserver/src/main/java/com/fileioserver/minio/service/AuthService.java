package com.fileioserver.minio.service;

import org.springframework.stereotype.Service;
import io.minio.admin.MinioAdminClient;
import io.minio.admin.UserInfo;
import io.minio.errors.MinioException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {
  private final MinioAdminClient adminClient;

  public UserInfo getUserInfo(String accessKey) {
    try {
      return adminClient.getUserInfo(accessKey);
    } catch (MinioException e) {

      throw new RuntimeException("获取用户信息失败: " + e.getMessage(), e);
      // return null;
    }
  }
}
