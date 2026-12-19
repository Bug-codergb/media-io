import { type Upload } from "@/api/interface";
import { getUploadFileURL, mergeFileChunk, uploadInit, uploadMinioObject } from "@/api/modules/upload";

/**
 * 上传模块专用网络层：
 * - 关闭全屏 loading 与请求去重取消（分片请求高频调用，不能复用页面级开关）
 * - 透传 AbortSignal，用于暂停/取消时中断在途请求
 */
const REQUEST_OPTIONS = { loading: false, cancel: false };

/** 上传初始化（大文件）：返回已上传分片、是否已上传过、总分片数 */
export function initMultipartUpload(params: Upload.ReqUploadInit, signal?: AbortSignal) {
  return uploadInit(params, { ...REQUEST_OPTIONS, signal });
}

/** 获取分片上传预签名 URL */
export function getChunkPresignedUrl(params: Upload.ReqChunkUrl, signal?: AbortSignal) {
  return getUploadFileURL(params, { ...REQUEST_OPTIONS, signal });
}

/** 合并分片 */
export function mergeMultipartUpload(params: Upload.ReqMergeChunk, signal?: AbortSignal) {
  return mergeFileChunk(params, { ...REQUEST_OPTIONS, signal });
}

/** 获取小文件上传预签名 URL */
export function getMiniFilePresignedUrl(params: Upload.ReqMiniFileUrl, signal?: AbortSignal) {
  return uploadMinioObject(params, { ...REQUEST_OPTIONS, signal });
}

/**
 * 直传对象到预签名 URL（MinIO PUT，不带任何鉴权头，凭证已在 URL 中）
 * 大文件分片与小文件整体上传共用
 * @param uploadUrl 预签名上传地址
 * @param blob 分片 Blob 或整个文件
 * @param signal 暂停/取消时中断请求
 */
export async function putToPresignedUrl(uploadUrl: string, blob: Blob, signal?: AbortSignal): Promise<void> {
  const response = await fetch(uploadUrl, { method: "PUT", body: blob, signal });
  if (!response.ok) {
    throw new Error(`上传失败（HTTP ${response.status}）`);
  }
}
