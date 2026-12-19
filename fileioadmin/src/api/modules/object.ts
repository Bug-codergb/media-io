import http from "@/api";

export const getObject = (params: any) => {
  return http.get("/minio/object/list", params, {});
};
export function getObjecDetial<T>(params: { bucket: string; key: string }) {
  return http.get<T>(`/minio/object/${params.bucket}/${params.key}`, {}, {});
}
export function getObjecPreviewURL<T>(params: {
  bucket: string;
  key: string;
  expireSeconds: number;
}) {
  return http.get<T>(
    `/minio/object/url/${params.bucket}/${params.key}`,
    { expireSeconds: params.expireSeconds },
    {},
  );
}
