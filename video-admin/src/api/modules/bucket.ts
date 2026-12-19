import http from "@/api";
export const getBuckets = (params: any) => {
  return http.get("/minio/buckets",params, {})
};
export const createBucket = (params: any) => {
  return http.post(`/minio/bucket/${params.bucket}?isPublic=${params.isPublic}`, {}, {})
}
export const deleteBucket=(id:string)=>{
  return http.delete(`/minio/bucket/${id}`, {});
}