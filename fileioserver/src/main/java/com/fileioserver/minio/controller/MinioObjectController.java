package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.MinioPageResult;
import com.fileioserver.minio.service.MinioBucketService;
import com.fileioserver.minio.service.MinioObjectService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/minio/object")
public class MinioObjectController {
  private final MinioObjectService fileService;

  public MinioObjectController(MinioObjectService fileService) {
    this.fileService = fileService;
  }

  /**
   * 分页查询桶下的文件和文件夹
   * GET
   * /minio/files/list?bucket=my-bucket&prefix=images/&pageSize=20&continuationToken=xxx
   */
  @GetMapping("/list")
  public Result<MinioPageResult> listFiles(
      @RequestParam String bucket,
      @RequestParam(required = false, defaultValue = "") String prefix,
      @RequestParam(required = false, defaultValue = "20") Integer pageSize,
      @RequestParam(required = false) String continuationToken) {

    try {
      MinioPageResult result = fileService.listObjects(bucket, prefix, pageSize, continuationToken);
      return Result.success(result, null, 200);
    } catch (Exception e) {
      return Result.success(null, "查询文件列表失败: " + e.getMessage(), 500);
    }
  }
}
