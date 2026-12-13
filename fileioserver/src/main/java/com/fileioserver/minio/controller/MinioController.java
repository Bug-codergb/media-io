package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.BucketInfo;
import com.fileioserver.minio.service.MinioService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/minio")
public class MinioController {

    private final MinioService minioService;

    public MinioController(MinioService minioService) {
        this.minioService = minioService;
    }

    /**
     * 创建桶
     * POST http://localhost:8080/minio/bucket/test-bucket
     */
    @PostMapping("/bucket/{bucketName}")
    public Map<String, Object> createBucket(@PathVariable String bucketName,
            @RequestParam(defaultValue = "false") boolean isPublic) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (minioService.bucketExists(bucketName)) {
                result.put("success", false);
                result.put("message", "桶已存在: " + bucketName);
                return result;
            }
            minioService.createBucket(bucketName, isPublic);
            result.put("success", true);
            result.put("message", "创建成功: " + bucketName);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "创建失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/bucket/{bucketName}")
    public Result<String> deleteBucket(
            @PathVariable String bucketName) {

        if (!minioService.bucketExists(bucketName)) {
            return Result.success("桶不存在: " + bucketName);
        }

        try {
            minioService.deleteBucket(bucketName);
            return Result.success("删除成功: " + bucketName);
        } catch (Exception e) {
            return Result.success("桶非空，无法删除。如需强制删除请加参数 force=true");
        }
    }

    /**
     * 列出所有桶
     * GET http://localhost:8080/minio/buckets
     */
    @GetMapping("/buckets")
    public Result<List<BucketInfo>> listBuckets() {
        List<BucketInfo> buckets = minioService.listBucketDetails();
        return Result.success(buckets);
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
}