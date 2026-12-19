package com.fileioserver.minio.controller;

import com.fileioserver.common.result.Result;
import com.fileioserver.minio.dto.Policy;
import com.fileioserver.minio.service.MinioBucketService;
import com.fileioserver.minio.service.PolicyService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/policy")
public class PolicyController {

    private final PolicyService policyService;
    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @PostMapping("/{bucketName}")
    public Result<Object> createBucketPolicy(@PathVariable String bucketName,
                                       @RequestBody Policy policy) {
        try {
            System.out.println(policy.getPolicyName());

            policyService.setBucketPolicy(policy.getPolicyName(),bucketName);
            return Result.success(null, "桶策略设置成功: " + bucketName, 200);
        } catch (Exception e) {
            return Result.success(null, "桶策略设置失败: " + e.getMessage(), 400);
        }
    }
    @GetMapping("/{bucketName}")
    public Result<Object> getBucketPolicy(@PathVariable String bucketName) {
        try {
            String policy = policyService.getBucketPolicy(bucketName);
            return Result.success(policy, "获取成功:", 200);
        } catch (Exception e) {
            String message = e.getMessage();
            return Result.success(null,   message.contains("not exist") ? "桶策略不存在":message, 400);
        }
    }
}
