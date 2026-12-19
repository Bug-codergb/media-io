<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import ProDrawer from "@/components/ProDrawer/index.vue";
import { formatFileSize } from "@/utils";
import {
  createUploadManager,
  type UploadStatus,
  type UploadTask,
} from "@/utils/upload";

type RowStatus = UploadStatus | "selected";

interface UploadRow {
  uid: string;
  file: File;
  /** 上传任务 id（入队后存在） */
  taskId?: string;
  status: RowStatus;
  progress: number;
  hashProgress: number;
  errorMsg?: string;
}

const props = withDefaults(
  defineProps<{ bucket?: string; object?: string }>(),
  {
    bucket: "",
    object: "",
  },
);

const isShow = ref(false);
const fileInputRef = ref<HTMLInputElement>();
const rows = reactive<UploadRow[]>([]);

// 上传管理器：阈值 10MB、分片 10MB、文件并发 5、分片并发 8、自动重试 3 次
const manager = createUploadManager({
  config: {
    largeFileThreshold: 10 * 1024 * 1024,
    chunkSize: 10 * 1024 * 1024,
    maxConcurrentFiles: 5,
    maxConcurrentChunks: 8,
    retryCount: 3,
  },
  onTaskChange: syncRow,
});

/** 任务状态/进度变更时同步到表格行 */
function syncRow(task: UploadTask) {
  const row = rows.find((item) => item.taskId === task.id);
  if (!row) return;
  row.status = task.status;
  row.progress = task.progress;
  row.hashProgress = task.hashProgress;
  row.errorMsg = task.errorMsg;
}

const getFileKey = (file: File) =>
  `${file.name}|${file.size}|${file.lastModified}`;

const handleFileChange = (e: Event) => {
  const input = e.currentTarget as HTMLInputElement;
  const fileList = input.files;
  if (!fileList) return;
  for (const file of fileList) {
    if (rows.some((item) => getFileKey(item.file) === getFileKey(file))) {
      ElMessage.warning(`文件【${file.name}】已选择`);
      continue;
    }
    rows.push({
      uid: `${file.name}-${file.size}-${file.lastModified}`,
      file,
      status: "selected",
      progress: 0,
      hashProgress: 0,
    });
  }
  input.value = "";
};

const selectUploadFile = () => fileInputRef.value?.click();

const startUpload = () => {
  const pending = rows.filter((item) => item.status === "selected");
  if (pending.length < 1) {
    ElMessage.warning("请选择文件");
    return;
  }

  for (const row of pending) {
    row.taskId = manager.addFile(row.file, props.bucket, props.object?.trim());
    row.status = "waiting";
  }
};

const pauseRow = (row: UploadRow) => manager.pause(row.taskId!);
const resumeRow = (row: UploadRow) => manager.resume(row.taskId!);
const cancelRow = (row: UploadRow) => manager.cancel(row.taskId!);
const retryRow = (row: UploadRow) => manager.retry(row.taskId!);

const removeRow = (row: UploadRow) => {
  if (row.taskId) manager.removeTask(row.taskId);
  const index = rows.indexOf(row);
  if (index !== -1) rows.splice(index, 1);
};

const STATUS_TEXT: Record<RowStatus, string> = {
  selected: "已选择",
  waiting: "等待中",
  hashing: "文件处理中",
  uploading: "上传中",
  paused: "已暂停",
  success: "上传成功",
  error: "上传失败",
  canceled: "已取消",
};

type TagType = "primary" | "success" | "warning" | "info" | "danger";
const STATUS_TAG: Record<RowStatus, TagType> = {
  selected: "info",
  waiting: "info",
  hashing: "warning",
  uploading: "primary",
  paused: "warning",
  success: "success",
  error: "danger",
  canceled: "info",
};

const statusText = (status: RowStatus) => STATUS_TEXT[status] ?? status;
const statusTag = (status: RowStatus): TagType => STATUS_TAG[status] ?? "info";
const rowProgress = (row: UploadRow) =>
  row.status === "hashing" ? row.hashProgress : row.progress;

const canPause = (row: UploadRow) =>
  ["waiting", "hashing", "uploading"].includes(row.status);
const canResume = (row: UploadRow) => row.status === "paused";
const canRetry = (row: UploadRow) => row.status === "error";
const canCancel = (row: UploadRow) =>
  ["waiting", "hashing", "uploading", "paused"].includes(row.status);
const canRemove = (row: UploadRow) =>
  ["selected", "success", "error", "canceled"].includes(row.status);

const showDrawer = () => {
  isShow.value = true;
};
defineExpose({ showDrawer });
</script>

<template>
  <ProDrawer
    v-model="isShow"
    title="文件上传"
    width="800"
    :isShowButton="false"
  >
    <template #footer>
      <span></span>
    </template>
    <div class="upload-dir">根目录/{{ object || "" }}</div>
    <div class="upload-tip">
      大小文件共用 {{ 5 }} 个并发槽位，大文件分片并发 {{ 8 }}，分片失败自动重试
      {{ 3 }} 次；超过 10MB 的文件自动分片（10MB/片）
    </div>
    <div class="control-btn">
      <div class="select-file-container">
        <input
          class="select-file-input"
          ref="fileInputRef"
          type="file"
          multiple
          title=""
          @change="handleFileChange"
        />
        <el-space>
          <el-button type="primary" @click="selectUploadFile"
            >选择文件</el-button
          >
          <span class="file-count-tip">共计 {{ rows.length }} 个文件</span>
        </el-space>
      </div>
      <el-button type="success" @click="startUpload">开始上传</el-button>
    </div>
    <el-table :data="rows" row-key="uid">
      <el-table-column prop="fileName" label="文件名称" min-width="220">
        <template #default="scope">
          <div class="mle" :title="scope.row.file.name">
            {{ scope.row.file.name }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="文件大小" width="110">
        <template #default="scope">{{
          formatFileSize(scope.row.file.size)
        }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tooltip
            v-if="scope.row.errorMsg"
            :content="scope.row.errorMsg"
            placement="top"
          >
            <el-text :type="statusTag(scope.row.status)">{{
              statusText(scope.row.status)
            }}</el-text>
          </el-tooltip>
          <el-text v-else :type="statusTag(scope.row.status)">{{
            statusText(scope.row.status)
          }}</el-text>
        </template>
      </el-table-column>
      <el-table-column label="上传进度" min-width="180">
        <template #default="scope">
          <el-progress
            :percentage="rowProgress(scope.row)"
            :stroke-width="6"
            :indeterminate="scope.row.status === 'hashing'"
            :status="scope.row.status === 'success' ? 'success' : undefined"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="scope">
          <el-space :size="4">
            <el-link
              v-if="canPause(scope.row)"
              size="small"
              type="warning"
              @click="pauseRow(scope.row)"
              >暂停</el-link
            >
            <el-link
              v-if="canResume(scope.row)"
              size="small"
              type="success"
              @click="resumeRow(scope.row)"
            >
              恢复
            </el-link>
            <el-link
              v-if="canRetry(scope.row)"
              size="small"
              type="primary"
              @click="retryRow(scope.row)"
              >重试</el-link
            >
            <el-link
              v-if="canCancel(scope.row)"
              size="small"
              type="danger"
              @click="cancelRow(scope.row)"
              >取消</el-link
            >
            <el-link
              v-if="canRemove(scope.row)"
              size="small"
              type="info"
              @click="removeRow(scope.row)"
              >移除</el-link
            >
          </el-space>
        </template>
      </el-table-column>
    </el-table>
  </ProDrawer>
</template>

<style scoped lang="scss">
.upload-tip {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
}
.upload-dir {
  margin-bottom: 16px;
  color: #606266;
  font-size: 14px;
}
.control-btn {
  display: flex;
  justify-content: space-between;
  margin: 10px 0;
}
.select-file-container {
  position: relative;
  overflow: hidden;
  .select-file-input {
    position: absolute;
    cursor: pointer;
    width: 180px;
    display: none;
  }
}
.file-count-tip {
  font-size: 14px;
  color: #606266;
}
.mle {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
