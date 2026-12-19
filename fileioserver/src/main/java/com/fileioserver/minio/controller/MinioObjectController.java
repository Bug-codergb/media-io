package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.MinioObject;
import com.fileioserver.minio.dto.MinioPageResult;
import com.fileioserver.minio.service.MinioBucketService;
import com.fileioserver.minio.service.MinioObjectService;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.MinioClient;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/minio/object")
public class MinioObjectController {
  private final MinioClient minioClient;
  private final MinioObjectService fileService;

  public MinioObjectController(MinioObjectService fileService,MinioClient minioClient) {
    this.fileService = fileService;
    this.minioClient = minioClient;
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
  @GetMapping("/{bucket}/{*key}")
  public Result<MinioObject> getObjectDetail(@PathVariable String bucket, @PathVariable String key){
    try{
      System.out.println(key);
      MinioObject minioObject = fileService.getObjectDetail(bucket,key);
      return Result.success(minioObject,"success",200);
    } catch (Exception e) {
      return Result.success(null,e.getMessage(),500);
    }
  }
  @GetMapping("/url/{bucket}/{*key}")
  public Result<String> getPresignedGetUrl(@PathVariable String bucket, @PathVariable  String key, @RequestParam int expireSeconds) {
    try{
      String objectKey = key.replaceFirst("^/+","");
      String URL = fileService.getPresignedGetUrl(bucket,objectKey,expireSeconds);
      return Result.success(URL,"success",200);
    } catch (Exception e) {
      return Result.success(null,e.getMessage(),500);
    }
  }
}
