<template>
  <div>
    <ProDrawer title="对象详情" v-model="isShow" width="40%">
      <el-descriptions title="对象信息" :column="1" label-width="120">
        <el-descriptions-item label="名称：">{{
          formData?.name
        }}</el-descriptions-item>
        <el-descriptions-item label="Last Modified：">{{
          formData?.lastModified
        }}</el-descriptions-item>
        <el-descriptions-item label="mime-type：">{{
          formData?.mimeType
        }}</el-descriptions-item>
        <el-descriptions-item label="ETAG：">
          {{ formData?.etag }}
        </el-descriptions-item>
        <el-descriptions-item label="size：">
          {{ formData?.size }}
        </el-descriptions-item>
      </el-descriptions>
      <el-descriptions title="预览信息" :column="1" label-width="120">
        <el-descriptions-item>
          <el-input
            v-model="previewURL"
            readonly
            type="textarea"
            :autosize="{ minRows: 4 }"
          ></el-input>
          <div class="cpoy-box">
            <el-link type="success">刷新</el-link>
            <el-link type="primary">复制</el-link>
          </div>
        </el-descriptions-item>
      </el-descriptions>
    </ProDrawer>
  </div>
</template>
<script setup lang="ts">
import { ref, defineExpose } from "vue";
import ProDrawer from "@/components/ProDrawer/index.vue";
import { getObjecDetial, getObjecPreviewURL } from "@/api/modules/object";
import { number } from "echarts/core";
interface IFormData {
  name: string;
  lastModified: string;
  mimeType: string;
  etag: string;
  size: number;
}
const isShow = ref(false);
const formData = ref<IFormData | null>(null);
const previewURL = ref<string>("");
const expireSeconds = ref<number>(3600);
async function getObject(bucket: string, key: string, fileName: string) {
  try {
    const res = await getObjecDetial<IFormData>({ bucket, key });
    if (res.code === 200) {
      formData.value = res.data ? { ...res.data, name: fileName } : null;
    }
  } catch (e) {}
}
async function getObjecPreview(bucket: string, key: string) {
  try {
    const res = await getObjecPreviewURL<string>({
      bucket,
      key,
      expireSeconds: expireSeconds.value,
    });
    if (res.code === 200) {
      previewURL.value = res.data ?? "";
    }
  } catch (e) {}
}
const showDrawer = (record: Record<string, any>) => {
  isShow.value = true;
  getObject(record.bucket, record.fullPath, record.name);
  getObjecPreview(record.bucket, record.fullPath);
};

defineExpose({
  showDrawer,
});
</script>
<style lang="scss" scoped>
.cpoy-box {
  display: flex;
  justify-content: end;
  width: 100%;
  margin: 6px 0;
  gap: 10px;
}
</style>
