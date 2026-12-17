import { type UploadConfig } from "./types";

/** 默认上传配置 */
export const DEFAULT_UPLOAD_CONFIG: UploadConfig = {
  largeFileThreshold: 10 * 1024 * 1024, // 10MB：超过则分片上传
  chunkSize: 10 * 1024 * 1024, // 10MB 分片
  maxConcurrentFiles: 5, // 最多同时上传 5 个文件
  maxConcurrentChunks: 5, // 每个大文件并发 8 个分片
  retryCount: 3, // 分片失败自动重试 3 次
};
