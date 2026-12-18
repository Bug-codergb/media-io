package com.fileioserver.minio.service;

import io.minio.GetBucketPolicyArgs;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetBucketPolicyRequest;
import software.amazon.awssdk.services.s3.model.GetBucketPolicyResponse;
import software.amazon.awssdk.services.s3.model.PutBucketPolicyRequest;

@Service
public class PolicyService {
    private final S3Client s3Client;
    public PolicyService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public void setBucketPolicy(String policy,String bucketName) {

        s3Client.putBucketPolicy(PutBucketPolicyRequest.builder()
                .bucket(bucketName)
                .policy(policy)
                .build());
    }
    public String getBucketPolicy(String bucketName) throws Exception {
        // 调用 SDK 获取桶策略
        GetBucketPolicyResponse response = s3Client.getBucketPolicy(
                GetBucketPolicyRequest.builder()
                        .bucket(bucketName)
                        .build()
        );
        return response.policy();
    }
}
