package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.*;
import com.fileioserver.minio.service.MultipartUploadService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/minio/multipart")
public class MultipartUploadController {

  private final MultipartUploadService multipartService;

  public MultipartUploadController(MultipartUploadService multipartService) {
    this.multipartService = multipartService;
  }

  /**
   * 1. 初始化分片上传（含断点续传检查、秒传检查）
   * POST /minio/multipart/init
   */
  @PostMapping("/init")
  public Result<MultipartInitResponse> init(@RequestBody MultipartInitRequest req) {
    try {
      MultipartInitResponse resp = multipartService.initUpload(req);
      return Result.success(resp, "初始化成功", 200);
    } catch (Exception e) {
      return Result.success(null, "初始化失败: " + e.getMessage(), 400);
    }
  }

  /**
   * 2. 获取分片上传的预签名 URL
   * POST /minio/multipart/chunk-url
   */
  @PostMapping("/chunk-url")
  public Result<Map<String, String>> getChunkUrl(@RequestBody ChunkUploadUrlRequest req) {
    try {
      String url = multipartService.getChunkUploadUrl(req);
      return Result.success(Map.of("uploadUrl", url), "获取上传地址成功", 200);
    } catch (Exception e) {
      return Result.success(null, "获取上传地址失败: " + e.getMessage(), 500);
    }
  }
  /*
      获取小文件直传URL
   */
  @PostMapping("/mini-file-url")
  public Result<Map<String, String>> getMiniFILEUrl(@RequestBody ChunkUploadUrlRequest req) {
    try {
      String url = multipartService.getMiniUploadUrl(req);
      return Result.success(Map.of("uploadUrl", url), "获取上传地址成功", 200);
    } catch (Exception e) {
      return Result.success(null, "获取上传地址失败: " + e.getMessage(), 500);
    }
  }
  /**
   * 3. 查询单个分片是否已上传
   * GET /minio/multipart/chunk-exists?bucket=xx&fileMd5=xx&chunkNumber=0
   */
  @GetMapping("/chunk-exists")
  public Result<Boolean> chunkExists(@RequestParam String bucket,
      @RequestParam String fileMd5,
      @RequestParam Integer chunkNumber) {
    try {
      return Result.success(multipartService.isChunkUploaded(bucket, fileMd5, chunkNumber), "查询成功", 200);
    } catch (Exception e) {
      return Result.success(null, "查询失败: " + e.getMessage(), 500);
    }
  }

  /**
   * 4. 查询上传进度
   * GET /minio/multipart/progress?bucket=xx&fileMd5=xx&totalChunks=10
   */
  @GetMapping("/progress")
  public Result<Map<String, Object>> progress(@RequestParam String bucket,
      @RequestParam String fileMd5,
      @RequestParam Integer totalChunks) {
    try {
      return Result.success(multipartService.getProgress(bucket, fileMd5, totalChunks), "查询进度成功", 200);
    } catch (Exception e) {
      return Result.success(null, "查询进度失败: " + e.getMessage(), 500);
    }
  }

  /**
   * 5. 合并分片
   * POST /minio/multipart/merge
   */
  @PostMapping("/merge")
  public Result<String> merge(@RequestBody MultipartMergeRequest req) {
    try {
      String path = multipartService.mergeChunks(req);
      return Result.success(path, "合并成功", 200);
    } catch (Exception e) {
      return Result.success(null, "合并失败: " + e.getMessage(), 500);
    }
  }

  /**
   * 6. 取消上传
   * DELETE /minio/multipart/abort?bucket=xx&fileMd5=xx&totalChunks=10
   */
  @DeleteMapping("/abort")
  public Result<String> abort(@RequestParam String bucket,
      @RequestParam String fileMd5,
      @RequestParam(required = false) Integer totalChunks) {
    try {
      multipartService.abortUpload(bucket, fileMd5, totalChunks);
      return Result.success("已取消", "取消成功", 200);
    } catch (Exception e) {
      return Result.success(null, "取消失败: " + e.getMessage(), 500);
    }
  }
}