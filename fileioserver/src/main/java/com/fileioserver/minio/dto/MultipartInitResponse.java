package com.fileioserver.minio.dto;

import lombok.Data;
import java.util.List;

/** 初始化分片上传响应 */
@Data
public class MultipartInitResponse {
  private String uploadId; // 上传任务ID（这里用 fileMd5）
  private String fileMd5;
  private Integer totalChunks; // 总分片数
  private Integer chunkSize; // 分片大小
  private List<Integer> uploadedChunks; // 已上传的分片序号（断点续传）
  private Boolean finished; // 是否已上传完成（秒传）
  private String finalPath; // 最终文件路径
}