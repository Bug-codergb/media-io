/**
 * 上传任务状态
 * - waiting   等待中（在队列中排队，未获得文件槽位）
 * - hashing   文件处理中（计算文件 hash / 初始化上传）
 * - uploading 上传中
 * - paused    已暂停（在途请求已取消，等待恢复）
 * - success   上传成功
 * - error     上传失败（可手动重试）
 * - canceled  已取消（整体从队列移除）
 */
export type UploadStatus =
  | "waiting"
  | "hashing"
  | "uploading"
  | "paused"
  | "success"
  | "error"
  | "canceled";

/** 上传配置项 */
export interface UploadConfig {
  /** 大文件阈值（字节）：不超过该值走小文件直传，超过则开启分片上传 */
  largeFileThreshold: number;
  /** 每个分片大小（字节） */
  chunkSize: number;
  /** 最多同时上传的文件数（大小文件共用槽位，超出则在队列中等待） */
  maxConcurrentFiles: number;
  /** 每个大文件一次并发上传的分片数（超出则在分片队列中等待） */
  maxConcurrentChunks: number;
  /** 分片上传失败后自动重试次数（超过则判定文件上传失败） */
  retryCount: number;
}

/** 上传任务（对外可见信息，实时通过 onTaskChange 回调返回） */
export interface UploadTask {
  /** 任务 id */
  id: string;
  fileName: string;
  fileSize: number;
  bucket: string;
  object: string;
  /** 是否大文件（分片上传） */
  isLarge: boolean;
  /** 当前状态 */
  status: UploadStatus;
  /** 总分片数（小文件为 0） */
  totalChunks: number;
  /** 已上传分片数 */
  uploadedChunks: number;
  /** 上传进度 0-100（以已上传分片 / 总分片计算） */
  progress: number;
  /** 文件 hash 计算进度 0-100（"文件处理中"阶段） */
  hashProgress: number;
  /** 文件 hash 值（计算完成后有值） */
  fileMd5?: string;
  /** 失败原因 */
  errorMsg?: string;
}

/** 任务状态/进度变更回调 */
export type UploadTaskListener = (task: UploadTask) => void;
