import { type UploadManagerOptions } from "./uploader";
import { UploadManager } from "./uploader";

export * from "./types";
export * from "./config";
export { UploadManager, type UploadManagerOptions };

/**
 * 创建上传管理器
 * @example
 * const manager = createUploadManager({
 *   config: { largeFileThreshold: 10 * 1024 * 1024, chunkSize: 10 * 1024 * 1024, maxConcurrentFiles: 5, maxConcurrentChunks: 8, retryCount: 3 },
 *   onTaskChange: task => console.log(task.status, task.progress)
 * });
 * const taskId = manager.addFile(file, "bucket-name");
 * manager.pause(taskId); manager.resume(taskId);
 * manager.cancel(taskId); manager.retry(taskId);
 */
export function createUploadManager(options?: UploadManagerOptions): UploadManager {
  return new UploadManager(options);
}
