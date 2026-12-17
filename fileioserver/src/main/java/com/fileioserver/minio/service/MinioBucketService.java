package com.fileioserver.minio.service;

import com.fileioserver.minio.dto.BucketInfo;
import io.minio.PutObjectArgs;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class MinioBucketService {

    private final S3Client s3Client;

    public MinioBucketService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    private void applyPublicReadPolicy(String bucketName) {
        String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/*"]
                    }
                  ]
                }
                """.formatted(bucketName);

        s3Client.putBucketPolicy(PutBucketPolicyRequest.builder()
                .bucket(bucketName)
                .policy(policy)
                .build());
    }

    /**
     * 创建桶
     */
    public void createBucket(String bucketName, boolean isPublic) {
        s3Client.createBucket(CreateBucketRequest.builder()
                .bucket(bucketName)
                .build());

        // 2. 需要公开时，附加桶策略
        if (isPublic) {
            applyPublicReadPolicy(bucketName);
        }

    }

    /**
     * 判断桶是否存在
     */
    public boolean bucketExists(String bucketName) {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build());
            return true;
        } catch (NoSuchBucketException e) {
            return false;
        }
    }

    private String getBucketAccess(String bucketName) {
        try {
            GetBucketPolicyResponse resp = s3Client.getBucketPolicy(
                    GetBucketPolicyRequest.builder()
                            .bucket(bucketName)
                            .build());

            String policy = resp.policy();
            // 策略里包含 Principal: "*" 且允许 GetObject，即为公开读
            if (policy != null && policy.contains("\"*\"") && policy.contains("s3:GetObject")) {
                return "public-read";
            }
            return "private";
        } catch (Exception e) {
            // 没有策略 = 私有
            return "private";
        }
    }

    /**
     * 列出所有桶
     */
    public List<BucketInfo> listBucketDetails() {
        List<Bucket> buckets = s3Client.listBuckets().buckets();
        List<BucketInfo> result = new ArrayList<>();

        for (Bucket bucket : buckets) {
            BucketInfo info = new BucketInfo(bucket.name(), bucket.creationDate());

            // 查询权限
            info.setAccess(getBucketAccess(bucket.name()));

            result.add(info);
        }
        return result;
    }

    /**
     * 设置桶为公开只读（视频/图片直链访问必需）
     */
    public void setBucketPublicRead(String bucketName) {
        String policy = """
                {
                  "Version": "2012-10-17",
                  "Statement": [
                    {
                      "Effect": "Allow",
                      "Principal": {"AWS": ["*"]},
                      "Action": ["s3:GetObject"],
                      "Resource": ["arn:aws:s3:::%s/*"]
                    }
                  ]
                }
                """.formatted(bucketName);

        s3Client.putBucketPolicy(PutBucketPolicyRequest.builder()
                .bucket(bucketName)
                .policy(policy)
                .build());
        System.out.println("桶已设置为公开只读: " + bucketName);
    }

    /**
     * 删除桶（桶必须为空才能删除）
     */
    public void deleteBucket(String bucketName) {
        s3Client.deleteBucket(DeleteBucketRequest.builder()
                .bucket(bucketName)
                .build());
        System.out.println("桶删除成功: " + bucketName);
    }
    public void createFolder(String bucket,String folderKey){
        if (!folderKey.endsWith("/")) {
            folderKey += "/";
        }
        PutObjectRequest req = PutObjectRequest.builder()
                .bucket(bucket)
                .key(folderKey)
                .build();

        // RequestBody.empty() 就是 0 字节
        s3Client.putObject(req, RequestBody.empty());
    }
}