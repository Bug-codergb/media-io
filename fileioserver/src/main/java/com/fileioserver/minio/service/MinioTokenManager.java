package com.fileioserver.minio.service;

import com.fileioserver.minio.config.MinioProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MinioTokenManager {

  private static final Logger log = LoggerFactory.getLogger(MinioTokenManager.class);

  private final MinioProperties props;
  private final RestClient restClient;

  /** 按 accessKey 缓存 token 信息 */
  private final ConcurrentHashMap<String, TokenInfo> tokenCache = new ConcurrentHashMap<>();

  public MinioTokenManager(MinioProperties props) {
    this.props = props;
    this.restClient = RestClient.builder()
        .baseUrl(props.getConsoleUrl())
        .build();
  }

  /**
   * 登录：用外部传入的 AK/SK 换取 token
   * 
   * @param accessKey 用户名
   * @param secretKey 密码
   * @return token
   */
  public String login(String accessKey, String secretKey) {
    if (accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank()) {
      throw new IllegalArgumentException("accessKey 和 secretKey 不能为空");
    }

    log.info("登录 MinIO Console, accessKey={}", accessKey);

    try {
      ResponseEntity<Void> response = restClient.post()
          .uri("/api/v1/login")
          .contentType(MediaType.APPLICATION_JSON)
          .body(Map.of(
              "accessKey", accessKey,
              "secretKey", secretKey))
          .retrieve()
          .toBodilessEntity();

      List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
      if (cookies == null || cookies.isEmpty()) {
        throw new IllegalStateException("MinIO Console 登录失败：未返回 Set-Cookie");
      }
      String token = cookies.stream()
          .filter(c -> c.startsWith("token="))
          .map(c -> c.split(";", 2)[0].substring("token=".length()))
          .findFirst()
          .orElseThrow(() -> new IllegalStateException("MinIO Console 登录失败：Cookie 中无 token"));

      // 缓存起来，11 小时后过期（MinIO 默认 12 小时）
      tokenCache.put(accessKey, new TokenInfo(token, LocalDateTime.now().plusHours(11)));

      log.info("MinIO Console 登录成功, accessKey={}, token 前10位={}",
          accessKey, token.substring(0, Math.min(10, token.length())));

      return token;
    } catch (RestClientException e) {
      // throw new RuntimeException("登录 MinIO Console 失败: " + e.getMessage(), e);
      return null;
    }

  }

  /**
   * 获取指定用户的有效 token，过期则用缓存的 secretKey 重新登录
   * 注意：需要 secretKey 才能刷新，所以缓存里也存一份
   */
  public String getToken(String accessKey, String secretKey) {
    TokenInfo info = tokenCache.get(accessKey);
    if (info != null && LocalDateTime.now().isBefore(info.expireAt)) {
      return info.token;
    }
    // 过期或不存在，重新登录
    return login(accessKey, secretKey);
  }

  /**
   * 强制刷新指定用户的 token
   */
  public String refreshToken(String accessKey, String secretKey) {
    return login(accessKey, secretKey);
  }

  /**
   * 登出：清除指定用户的缓存
   */
  public void logout(String accessKey) {
    tokenCache.remove(accessKey);
    log.info("已登出, accessKey={}", accessKey);
  }

  /**
   * 清除所有缓存
   */
  public void clearAll() {
    tokenCache.clear();
  }

  /** token 缓存结构 */
  private record TokenInfo(String token, LocalDateTime expireAt) {
  }
}