import http from "@/api";
import { type Upload } from "@/api/interface/index";

/**
 * @description 文件上传
 * @param params FormData
 * @returns Promise<Upload.ResFileUrl>
 */
export const uploadImg = (params: FormData) => {
  return http.post<Upload.ResFileUrl>( `/file/upload/img`, params, { cancel: false });
};

/**
 * @description 视频上传
 * @param params FormData
 * @returns Promise<Upload.ResFileUrl>
 */
export const uploadVideo = (params: FormData) => {
  return http.post<Upload.ResFileUrl>(  `/file/upload/video`, params, { cancel: false });
};
