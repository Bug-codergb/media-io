import http from "@/api";
import { type Upload } from "@/api/interface/index";


export const uploadInit = (params: FormData) => {
  return http.post<any>( `/minio/multipart/init`, params, { cancel: false });
};

//获取上传预签名url
export const getUploadFileURL=(params:any)=>{
  return http.post<any>( `/minio/multipart/chunk-url`,params );
}
export const mergeFileChunk=(params:any)=>{
  return http.post<any>("/minio/multipart/merge",params)
}