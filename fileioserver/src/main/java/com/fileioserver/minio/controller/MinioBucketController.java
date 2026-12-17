package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.BucketInfo;
import com.fileioserver.minio.dto.Folder;
import com.fileioserver.minio.service.MinioBucketService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/minio")
public class MinioBucketController {

    private final MinioBucketService minioService;

    public MinioBucketController(MinioBucketService minioService) {
        this.minioService = minioService;
    }

    /**
     * 创建桶
     * POST http://localhost:8080/minio/bucket/test-bucket
     */
    @PostMapping("/bucket/{bucketName}")
    public Result<Object> createBucket(@PathVariable String bucketName,
            @RequestParam(defaultValue = "false") boolean isPublic) {
        try {
            if (minioService.bucketExists(bucketName)) {

                return Result.success(null, "桶已存在: " + bucketName, 400);
            }
            minioService.createBucket(bucketName, isPublic);
            return Result.success(null, "桶创建成功: " + bucketName, 200);
        } catch (Exception e) {
            return Result.success(null, "创建失败: " + e.getMessage(), 500);
        }
    }

    @DeleteMapping("/bucket/{bucketName}")
    public Result<String> deleteBucket(
            @PathVariable String bucketName) {

        if (!minioService.bucketExists(bucketName)) {
            return Result.success("桶不存在: " + bucketName, null, 400);
        }

        try {
            minioService.deleteBucket(bucketName);
            return Result.success("删除成功: " + bucketName, null, null);
        } catch (Exception e) {
            return Result.success("桶非空，无法删除", "桶非空，无法删除", 400);
        }
    }

    /**
     * 列出所有桶
     * GET http://localhost:8080/minio/buckets
     */
    @GetMapping("/buckets")
    public Result<List<BucketInfo>> listBuckets() {
        List<BucketInfo> buckets = minioService.listBucketDetails();
        return Result.success(buckets, null, null);
    }

    /**
     * 设置桶为公开只读
     * PUT http://localhost:8080/minio/bucket/test-bucket/public
     */
    @PutMapping("/bucket/{bucketName}/public")
    public Map<String, Object> setPublic(@PathVariable String bucketName) {
        Map<String, Object> result = new HashMap<>();
        try {
            minioService.setBucketPublicRead(bucketName);
            result.put("success", true);
            result.put("message", "已设置为公开只读: " + bucketName);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "设置失败: " + e.getMessage());
        }
        return result;
    }
    @PostMapping("/folder")
    public Result<Object> createFolder(@RequestBody Folder req){
        try{
            minioService.createFolder(req.getBucket(),req.getFolderName());
            return Result.success(null,"ok",200);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}