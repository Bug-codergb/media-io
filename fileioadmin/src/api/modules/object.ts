import http from "@/api";
export const getObject = (params: any) => {
  return http.get("/minio/object/list", params, {});
};
