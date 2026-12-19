import { generateUUID } from "@/utils";

import { DEFAULT_UPLOAD_CONFIG } from "./config";
import { calcFileMD5 } from "./file-md5";
import {
  getChunkPresignedUrl,
  getMiniFilePresignedUrl,
  initMultipartUpload,
  mergeMultipartUpload,
  putToPresignedUrl,
} from "./request";
import {
  type UploadConfig,
  type UploadTask,
  type UploadTaskListener,
} from "./types";

/** 运行时任务：在对外任务信息基础上附带调度所需的内部字段 */
interface RuntimeTask extends UploadTask {
  file: File;
  /** 分片大小（字节） */
  chunkSize: number;
  /** 已上传分片序号集合 */
  uploadedChunkSet: Set<number>;
  /** 控制该任务全部在途网络请求（暂停/取消/失败时 abort） */
  abortController: AbortController | null;
  /** 手动重试标记：完全重新上传，忽略后端返回的已上传分片 */
  skipResume: boolean;
}

export interface UploadManagerOptions {
  /** 上传配置（可选字段，缺省使用默认配置） */
  config?: Partial<UploadConfig>;
  /** 任务状态/进度实时回调 */
  onTaskChange?: UploadTaskListener;
}

const sleep = (ms: number) =>
  new Promise<void>((resolve) => setTimeout(resolve, ms));

function removeFromArray<T>(array: T[], item: T): void {
  const index = array.indexOf(item);
  if (index !== -1) array.splice(index, 1);
}

/**
 * 企业级大文件上传管理器
 *
 * - 文件级并发槽位（maxConcurrentFiles），大小文件共用；队列中任务等待补位
 * - 大文件分片并发（maxConcurrentChunks），分片队列等待
 * - 分片失败自动重试（retryCount），超过次数判定文件失败
 * - 暂停：取消在途请求并释放文件槽位，队列中其他文件补位
 * - 恢复：重新排队，已上传分片不重传（后端 init 返回已上传分片）
 * - 取消：取消在途请求并整体移出队列
 * - 手动重试：仅失败任务可触发，完全重新上传
 * - 断点续传 / 秒传：上传前计算 hash，init 接口返回已完成与已传分片
 */
export class UploadManager {
  readonly config: UploadConfig;
  private tasks = new Map<string, RuntimeTask>();
  /** 等待队列（入队顺序即调度顺序） */
  private waitingQueue: RuntimeTask[] = [];
  /** 当前占用文件槽位的任务数 */
  private activeCount = 0;
  private listener: UploadTaskListener | null = null;

  constructor(options: UploadManagerOptions = {}) {
    this.config = { ...DEFAULT_UPLOAD_CONFIG, ...options.config };
    this.listener = options.onTaskChange ?? null;
  }

  /**
   * 添加文件进入上传队列（自动开始调度），返回任务 id
   * 通过 onTaskChange 实时接收该任务的状态与进度
   */
  addFile(file: File, bucket: string, object: string): string {
    const isLarge = file.size > this.config.largeFileThreshold;
    const task: RuntimeTask = {
      id: generateUUID(),
      file,
      fileName: file.name,
      fileSize: file.size,
      bucket,
      object,
      isLarge,
      chunkSize: this.config.chunkSize,
      status: "waiting",
      totalChunks: isLarge ? Math.ceil(file.size / this.config.chunkSize) : 0,
      uploadedChunks: 0,
      uploadedChunkSet: new Set(),
      progress: 0,
      hashProgress: 0,
      abortController: null,
      skipResume: false,
    };
    this.tasks.set(task.id, task);
    this.waitingQueue.push(task);
    this.notify(task);
    this.schedule();
    return task.id;
  }

  /**
   * 暂停任务：
   * - 队列中等待的任务直接暂停（不再参与调度）
   * - 正在上传的任务取消在途网络请求（分片整体不从队列丢弃）
   * - 释放文件槽位，队列中其他文件自动补位；恢复时需重新排队
   */
  pause(id: string): void {
    const task = this.tasks.get(id);
    if (!task) return;
    if (
      task.status !== "waiting" &&
      task.status !== "hashing" &&
      task.status !== "uploading"
    )
      return;
    removeFromArray(this.waitingQueue, task);
    task.status = "paused";
    // 取消在途网络请求（正在上传的分片 / 初始化请求）
    task.abortController?.abort();
    // 槽位由 processTask 收尾时释放并自动补位；hashing 中的任务在 hash 计算完成后退出并释放槽位
    this.notify(task);
  }

  /**
   * 恢复任务：重新排队（重新等待文件槽位），已上传分片不重传
   */
  resume(id: string): void {
    const task = this.tasks.get(id);
    if (!task || task.status !== "paused") return;
    task.status = "waiting";
    this.waitingQueue.push(task);
    this.notify(task);
    this.schedule();
  }

  /**
   * 取消任务：取消在途网络请求，整体从队列移除（不可恢复）
   */
  cancel(id: string): void {
    const task = this.tasks.get(id);
    if (!task) return;
    if (task.status === "success" || task.status === "canceled") return;
    removeFromArray(this.waitingQueue, task);
    task.status = "canceled";
    task.abortController?.abort();
    this.notify(task);
  }

  /**
   * 手动重试：仅上传失败的任务可触发；重试时完全重新上传该文件
   */
  retry(id: string): void {
    const task = this.tasks.get(id);
    if (!task || task.status !== "error") return;
    task.status = "waiting";
    task.errorMsg = undefined;
    task.skipResume = true; // 忽略断点续传记录，全量重传
    task.uploadedChunkSet.clear();
    task.uploadedChunks = 0;
    task.progress = 0;
    task.hashProgress = 0;
    this.waitingQueue.push(task);
    this.notify(task);
    this.schedule();
  }

  getTask(id: string): UploadTask | undefined {
    return this.tasks.get(id);
  }

  /** 全部任务快照（按加入顺序） */
  getTaskList(): UploadTask[] {
    return [...this.tasks.values()];
  }

  /** 移除已结束（成功/取消/失败）的任务记录 */
  removeTask(id: string): void {
    const task = this.tasks.get(id);
    if (!task) return;
    if (
      task.status !== "success" &&
      task.status !== "canceled" &&
      task.status !== "error"
    )
      return;
    removeFromArray(this.waitingQueue, task);
    this.tasks.delete(id);
  }

  private notify(task: RuntimeTask): void {
    this.listener?.(task);
  }

  /** 调度：将队列头部任务补入空闲文件槽位 */
  private schedule(): void {
    while (
      this.activeCount < this.config.maxConcurrentFiles &&
      this.waitingQueue.length > 0
    ) {
      const task = this.waitingQueue.shift()!;
      if (task.status !== "waiting") continue;
      this.activeCount++;
      task.abortController = new AbortController();
      void this.processTask(task)
        .catch(() => {})
        .finally(() => {
          // 释放槽位（上传完成/暂停/取消/失败），队列中其他文件补位
          this.activeCount--;
          this.schedule();
        });
    }
  }

  private async processTask(task: RuntimeTask): Promise<void> {
    try {
      if (task.isLarge) {
        await this.processLargeFile(task);
      } else {
        await this.processSmallFile(task);
      }
    } catch (error) {
      // 暂停/取消引起的中断不属于失败
      if (task.status !== "paused" && task.status !== "canceled") {
        task.status = "error";
        task.errorMsg = error instanceof Error ? error.message : String(error);
        this.notify(task);
      }
    }
  }

  /** 大文件：hash -> 初始化（断点续传/秒传）-> 并发分片上传 -> 合并 */
  private async processLargeFile(task: RuntimeTask): Promise<void> {
    const signal = task.abortController!.signal;

    // 1. 文件处理中：计算文件 hash（秒传/断点续传依据）
    task.status = "hashing";
    task.hashProgress = 0;
    this.notify(task);
    if (!task.fileMd5) {
      task.fileMd5 = await calcFileMD5(task.file, (percent) => {
        task.hashProgress = percent;
        this.notify(task);
      });
    }
    if (this.isInterrupted(task)) return;

    // 2. 初始化上传：返回是否已上传过（秒传）与未上传分片（断点续传）
    const initRes = await initMultipartUpload(
      {
        bucket: task.bucket,
        fileName: task.fileName,
        fileMd5: task.fileMd5,
        fileSize: task.fileSize,
        chunkSize: task.chunkSize,
      },
      signal,
    );
    if (this.isInterrupted(task)) return;

    const initData = initRes.data;
    task.totalChunks = initData.totalChunks || task.totalChunks;
    if (initData.finished) {
      this.markSuccess(task); // 秒传
      return;
    }

    // 恢复：合并后端返回的已上传分片与本地记录（两者取并集，重复分片 PUT 幂等）
    const uploadedSet = task.skipResume
      ? task.uploadedChunkSet
      : new Set<number>([
          ...(initData.uploadedChunks ?? []),
          ...task.uploadedChunkSet,
        ]);
    task.uploadedChunkSet = uploadedSet;
    task.uploadedChunks = uploadedSet.size;
    task.progress =
      task.totalChunks > 0
        ? Math.round((uploadedSet.size / task.totalChunks) * 100)
        : 0;
    task.status = "uploading";
    this.notify(task);

    // 3. 并发上传未上传的分片（分片级并发池，队列中分片等待）
    const pendingChunks: number[] = [];
    for (let i = 0; i < task.totalChunks; i++) {
      if (!uploadedSet.has(i)) pendingChunks.push(i);
    }
    let cursor = 0;
    const workerCount = Math.min(
      this.config.maxConcurrentChunks,
      pendingChunks.length,
    );
    const workers = Array.from({ length: workerCount }, () =>
      this.runChunkWorker(task, pendingChunks, () => cursor++, signal),
    );
    await Promise.all(workers);
    if (this.isInterrupted(task)) return;

    // 4. 全部分片上传完毕，调用合并接口
    await mergeMultipartUpload(
      {
        bucket: task.bucket,
        fileMd5: task.fileMd5!,
        fileName: task.object
          ? `${task.object}${task.fileName}`
          : task.fileName,
        totalChunks: task.totalChunks,
      },
      signal,
    );
    if (this.isInterrupted(task)) return;
    this.markSuccess(task);
  }

  /** 分片上传 worker：从分片队列取任务，含自动重试 */
  private async runChunkWorker(
    task: RuntimeTask,
    pendingChunks: number[],
    nextChunk: () => number,
    signal: AbortSignal,
  ): Promise<void> {
    while (true) {
      if (task.status !== "uploading") return; // 暂停/取消/失败
      const index = nextChunk();
      if (index >= pendingChunks.length) return;
      const chunkNumber = pendingChunks[index];

      // 1 次正常上传 + retryCount 次自动重试
      for (let attempt = 0; attempt <= this.config.retryCount; attempt++) {
        if (task.status !== "uploading") return;
        try {
          // 每次尝试都重新获取预签名 URL（URL 可能过期）
          const urlRes = await getChunkPresignedUrl(
            { bucket: task.bucket, fileMd5: task.fileMd5!, chunkNumber },
            signal,
          );
          const start = chunkNumber * task.chunkSize;
          const end = Math.min(start + task.chunkSize, task.fileSize);
          await putToPresignedUrl(
            urlRes.data.uploadUrl,
            task.file.slice(start, end),
            signal,
          );

          task.uploadedChunkSet.add(chunkNumber);
          task.uploadedChunks = task.uploadedChunkSet.size;
          task.progress = Math.round(
            (task.uploadedChunks / task.totalChunks) * 100,
          );
          this.notify(task);
          break; // 本分片成功，处理下一个
        } catch (error) {
          if (task.status !== "uploading") return; // 暂停/取消/其他分片失败导致的中断
          if (attempt >= this.config.retryCount) {
            // 超过重试次数仍失败 => 判定该文件上传失败
            this.markFileFailed(task, chunkNumber, error);
            return;
          }
          await sleep(500 * (attempt + 1)); // 退避后重试
        }
      }
    }
  }

  /** 小文件：计算 hash -> 获取预签名 URL -> 整体直传（同样占用文件槽位，参与并发） */
  private async processSmallFile(task: RuntimeTask): Promise<void> {
    const signal = task.abortController!.signal;

    // 1. 文件处理中：计算文件 hash（预签名 URL 依据）
    if (!task.fileMd5) {
      task.status = "hashing";
      task.hashProgress = 0;
      this.notify(task);
      task.fileMd5 = await calcFileMD5(task.file, (percent) => {
        task.hashProgress = percent;
        this.notify(task);
      });
    }
    if (this.isInterrupted(task)) return;

    // 2. 获取预签名 URL 后整体直传
    task.status = "uploading";
    this.notify(task);

    for (let attempt = 0; attempt <= this.config.retryCount; attempt++) {
      if (task.status !== "uploading") return;
      try {
        const urlRes = await getMiniFilePresignedUrl(
          {
            bucket: task.bucket,
            fileName: task.object
              ? `${task.object}${task.fileName}`
              : task.fileName,
            fileMd5: task.fileMd5,
          },
          signal,
        );
        await putToPresignedUrl(urlRes.data.uploadUrl, task.file, signal);
        this.markSuccess(task);
        return;
      } catch (error) {
        if (task.status !== "uploading") return; // 暂停/取消
        if (attempt >= this.config.retryCount) {
          task.status = "error";
          task.errorMsg =
            error instanceof Error ? error.message : String(error);
          this.notify(task);
          return;
        }
        await sleep(500 * (attempt + 1));
      }
    }
  }

  /** 任务已被暂停/取消/失败（每阶段 await 之后检查） */
  private isInterrupted(task: RuntimeTask): boolean {
    return (
      task.status === "paused" ||
      task.status === "canceled" ||
      task.status === "error"
    );
  }

  private markSuccess(task: RuntimeTask): void {
    task.status = "success";
    task.uploadedChunks = task.totalChunks;
    task.progress = 100;
    this.notify(task);
  }

  /** 判定文件失败：标记状态并中断其余在途分片请求 */
  private markFileFailed(
    task: RuntimeTask,
    chunkNumber: number,
    error: unknown,
  ): void {
    if (task.status === "uploading") {
      task.status = "error";
      task.errorMsg = `分片 ${chunkNumber} 上传失败：${error instanceof Error ? error.message : String(error)}`;
      this.notify(task);
    }
    task.abortController?.abort();
  }
}
