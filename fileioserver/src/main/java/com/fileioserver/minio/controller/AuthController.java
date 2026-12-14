package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.config.MinioProperties;
import com.fileioserver.minio.service.AuthService;
import com.fileioserver.minio.service.MinioTokenManager;

import io.minio.admin.UserInfo;

import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

  private final MinioTokenManager tokenManager;
  private final MinioProperties props;
  private final AuthService authService;

  public AuthController(AuthService authService, MinioTokenManager tokenManager, MinioProperties props) {
    this.authService = authService;
    this.tokenManager = tokenManager;
    this.props = props;
  }

  @PostMapping("/login")
  public Result<Map<String, Object>> login(@RequestBody Map<String, String> req) {
    String accessKey = req.get("accessKey");
    String secretKey = req.get("secretKey");

    if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
      throw new IllegalArgumentException("accessKey 和 secretKey 不能为空");
    }

    String token = tokenManager.login(accessKey, secretKey);

    if (token == null) {
      return Result.success(null, "登录失败，请检查 accessKey 和 secretKey 是否正确", 400);
    }
    Map<String, Object> data = new HashMap<>();
    data.put("token", token);
    data.put("accessKey", accessKey);
    data.put("consoleUrl", "");

    return Result.success(data, null, null);
  }

  /**
   * 登出
   * POST /api/logout
   */
  @PostMapping("/logout")
  public Result<String> logout() {
    // tokenManager.clear();
    return Result.success("已登出", null, null);
  }

  /**
   * 获取当前登录用户信息（前端刷新页面时用来校验 token 是否有效）
   * GET /api/userinfo
   * 
   * @GetMapping("/userinfo")
   * public Result<Map<String, Object>> userinfo() {
   * String token = tokenManager.getToken();
   * Map<String, Object> data = new HashMap<>();
   * data.put("accessKey", props.getAccessKey());
   * data.put("tokenValid", token != null);
   * return Result.success(data, null, null);
   * }
   */
}