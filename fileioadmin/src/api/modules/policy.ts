import http from "@/api";
export const getBucket = (params: { bucket: string }) => {
  return http.get(`/policy/${params.bucket}`, params, {});
};
