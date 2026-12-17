package com.fileioserver.minio.service;

import com.fileioserver.minio.dto.*;

import io.minio.*;
import io.minio.Http.Method;
import io.minio.messages.DeleteRequest;
import io.minio.messages.DeleteResult;
import io.minio.messages.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class MultipartUploadService {

  private static final Logger log = LoggerFactory.getLogger(MultipartUploadService.class);

  /** 分片临时目录前缀 */
  private static final String CHUNK_PREFIX = ".chunks/";

  /** 最终文件目录 */
  private static final String FINAL_PREFIX = "files/";
  /** 预签名URL有效期（分钟） */
  private static final int URL_EXPIRE_MINUTES = 60;

  private final MinioClient minioClient;

  public MultipartUploadService(MinioClient minioClient) {
    this.minioClient = minioClient;
  }

  /**
   * 1. 初始化分片上传
   * 检查已上传分片，支持断点续传和秒传
   */
  public MultipartInitResponse initUpload(MultipartInitRequest req) throws Exception {
    String bucket = req.getBucket();
    String fileMd5 = req.getFileMd5();
    int chunkSize = req.getChunkSize() != null && req.getChunkSize() > 0
        ? req.getChunkSize()
        : 10 * 1024 * 1024; // 默认 10MB

    // 校验桶是否存在
    boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
    if (!exists) {
      throw new IllegalArgumentException("桶不存在: " + bucket);
    }

    // 计算总分片数
    int totalChunks = (int) Math.ceil((double) req.getFileSize() / chunkSize);

    MultipartInitResponse resp = new MultipartInitResponse();
    resp.setUploadId(fileMd5);
    resp.setFileMd5(fileMd5);
    resp.setTotalChunks(totalChunks);
    resp.setChunkSize(chunkSize);
    resp.setFinalPath(FINAL_PREFIX + req.getFileName());

    System.out.println(resp.getFinalPath());
    // 检查最终文件是否已存在（秒传）
    String finalPath = resp.getFinalPath();
    try {
      minioClient.statObject(StatObjectArgs.builder()
          .bucket(bucket)
          .object(finalPath)
          .build());
      // 文件已存在，秒传成功
      resp.setFinished(true);
      resp.setUploadedChunks(IntStream.range(0, totalChunks).boxed().collect(Collectors.toList()));
      log.info("秒传命中: {}", finalPath);
      return resp;
    } catch (Exception e) {
      // 文件不存在，继续正常流程
      resp.setFinished(false);
    }

    // 查询已上传的分片（断点续传）
    List<Integer> uploaded = listUploadedChunks(bucket, fileMd5, totalChunks);
    resp.setUploadedChunks(uploaded);

    log.info("初始化分片上传 fileMd5={}, 总分片={}, 已上传={}", fileMd5, totalChunks, uploaded.size());
    return resp;
  }

  /**
   * 2. 获取分片上传的预签名 URL
   * 前端拿到 URL 后直接 PUT 上传，不经过后端
   */
  public String getChunkUploadUrl(ChunkUploadUrlRequest req) throws Exception {
    String chunkPath = CHUNK_PREFIX + req.getFileMd5() + "/" + req.getChunkNumber();

    return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
        .method(Method.PUT)
        .bucket(req.getBucket())
        .object(chunkPath)
        .expiry(URL_EXPIRE_MINUTES, TimeUnit.MINUTES)
        .build());
  }
  public String getMiniUploadUrl(ChunkUploadUrlRequest req) throws Exception {
    //String chunkPath = "smallFiles/"+req.getFileMd5()+"/"+req.getFileName();
    return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
            .method(Method.PUT)
            .bucket(req.getBucket())
            .object(req.getFileName())
            .expiry(URL_EXPIRE_MINUTES, TimeUnit.MINUTES)
            .build());
  }

  /**
   * 3. 查询某个分片是否已上传（前端重试时用）
   */
  public boolean isChunkUploaded(String bucket, String fileMd5, Integer chunkNumber) throws Exception {
    String chunkPath = CHUNK_PREFIX + fileMd5 + "/" + chunkNumber;
    try {
      minioClient.statObject(StatObjectArgs.builder()
          .bucket(bucket)
          .object(chunkPath)
          .build());
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * 4. 合并所有分片
   * 使用 composeObject 在 MinIO 服务端合并，不占用应用服务器带宽
   */
  public String mergeChunks(MultipartMergeRequest req) throws Exception {
    String bucket = req.getBucket();
    String fileMd5 = req.getFileMd5();
    int totalChunks = req.getTotalChunks();

    // 校验所有分片是否都已上传
    List<Integer> uploaded = listUploadedChunks(bucket, fileMd5, totalChunks);
    if (uploaded.size() < totalChunks) {
      System.out.println(uploaded.size());
      System.out.println(totalChunks);
      List<Integer> missing = new ArrayList<>();
      for (int i = 0; i < totalChunks; i++) {
        if (!uploaded.contains(i))
          missing.add(i);
      }
      throw new IllegalStateException("分片不完整，缺失: " + missing);
    }

    // 构建分片源列表（必须按序号排序）
    List<SourceObject> sources = IntStream.range(0, totalChunks)
        .mapToObj(i -> SourceObject.builder()
            .bucket(bucket)
            .object(CHUNK_PREFIX + fileMd5 + "/" + i)
            .build())
        .collect(Collectors.toList());

    System.out.println(req.getFileName());
    String finalPath = req.getFileName();//FINAL_PREFIX + "/" + req.getFileName();

    // 服务端合并
    minioClient.composeObject(ComposeObjectArgs.builder()
        .bucket(bucket)
        .object(finalPath)
        .sources(sources)
        .build());

    log.info("分片合并完成: {} (共 {} 片)", finalPath, totalChunks);

    // 异步清理分片
    cleanChunksAsync(bucket, fileMd5, totalChunks);

    return finalPath;
  }

  /**
   * 5. 取消上传，清理已上传的分片
   */
  public void abortUpload(String bucket, String fileMd5, Integer totalChunks) throws Exception {
    cleanChunksAsync(bucket, fileMd5, totalChunks != null ? totalChunks : 10000);
    log.info("已取消上传并清理分片: {}", fileMd5);
  }

  /**
   * 6. 查询上传进度
   */
  public Map<String, Object> getProgress(String bucket, String fileMd5, Integer totalChunks) throws Exception {
    List<Integer> uploaded = listUploadedChunks(bucket, fileMd5, totalChunks);
    Map<String, Object> result = new HashMap<>();
    result.put("fileMd5", fileMd5);
    result.put("totalChunks", totalChunks);
    result.put("uploadedChunks", uploaded);
    result.put("uploadedCount", uploaded.size());
    result.put("percent", totalChunks > 0 ? (uploaded.size() * 100 / totalChunks) : 0);
    return result;
  }

  /* ==================== 私有方法 ==================== */

  /**
   * 查询已上传的分片序号列表
   */
  private List<Integer> listUploadedChunks(String bucket, String fileMd5, int totalChunks) throws Exception {
    String prefix = CHUNK_PREFIX+fileMd5+"/";
    List<Integer> uploaded = new ArrayList<>();

    Iterable<Result<Item>> results = minioClient.listObjects(ListObjectsArgs.builder()
        .bucket(bucket)
        .prefix(prefix)
        .recursive(true)
        .build());

    for (Result<Item> result : results) {
      Item item = result.get();
      String name = item.objectName();
      // 提取分片序号
      String numStr = name.substring(prefix.length());
      System.out.println(numStr);
      try {
        int num = Integer.parseInt(numStr);
        if (num >= 0 && num < totalChunks) {
          uploaded.add(num);
        }
      } catch (NumberFormatException e) {
        // 忽略非数字文件
        System.out.println(e.getMessage()+"message");
      }
    }

    Collections.sort(uploaded);
    return uploaded;
  }

  /**
   * 清理分片文件
   */
  private void cleanChunksAsync(String bucket, String fileMd5, int totalChunks) {
    new Thread(() -> {
      try {
        List<DeleteRequest.Object> objects = IntStream.range(0, totalChunks)
            .mapToObj(i -> new DeleteRequest.Object(CHUNK_PREFIX + fileMd5 + "/" + i))
            .collect(Collectors.toList());

        // 批量删除
        Iterable<Result<DeleteResult.Error>> results = minioClient.removeObjects(
            RemoveObjectsArgs.builder()
                .bucket(bucket)
                .objects(objects)
                .build());

        // 必须遍历才会真正执行删除
        for (Result<DeleteResult.Error> result : results) {
          DeleteResult.Error error = result.get();
          if (error != null) {
            log.warn("删除分片失败: {}", error.objectName());
          }
        }
        log.info("分片清理完成: {}", fileMd5);
      } catch (Exception e) {
        log.error("清理分片异常: {}", e.getMessage());
      }
    }).start();
  }
}