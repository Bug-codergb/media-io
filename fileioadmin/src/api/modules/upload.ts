import http from "@/api";
import { type Upload } from "@/api/interface";

/**
 * @description 上传初始化（大文件）：返回已上传分片、是否已上传过（秒传）、总分片数
 */
export const uploadInit = (params: Upload.ReqUploadInit, config = {}) => {
  return http.post<Upload.ResUploadInit>(
    "/minio/multipart/init",
    params,
    config,
  );
};

/**
 * @description 获取分片上传预签名 URL
 */
export const getUploadFileURL = (params: Upload.ReqChunkUrl, config = {}) => {
  return http.post<Upload.ResChunkUrl>(
    "/minio/multipart/chunk-url",
    params,
    config,
  );
};

/**
 * @description 合并分片（分片全部上传完毕后调用）
 */
export const mergeFileChunk = (params: Upload.ReqMergeChunk, config = {}) => {
  return http.post("/minio/multipart/merge", params, config);
};

/**
 * @description 获取小文件上传预签名 URL（响应结构同分片预签名：{ uploadUrl }）
 */
export const uploadMinioObject = (params: Upload.ReqMiniFileUrl, config = {}) => {
  return http.post<Upload.ResChunkUrl>(
    "/minio/multipart/mini-file-url",
    params,
    config,
  );
};
