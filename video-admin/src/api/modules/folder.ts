import http from "@/api";
export const createFolder = (params: any) => {
  return http.post<Record<string, any>>("/minio/folder", params, {});
};
