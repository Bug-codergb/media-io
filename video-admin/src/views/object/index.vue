<template>
  <div class="table-box g-object-list">
    <ProTable
      ref="proTableRef"
      :requestApi="getObject"
      :dataCallback="dataCallback"
      :columns="columns"
      :initParam="initParam"
    >
      <template #tableHeader>
        <SearchForm
          ref="searchForm"
          @onFolderClick="handlSearchFormFolderClick"
        />
      </template>
      <template #toolButton>
        <el-button type="primary" @click="handleUploadFile">文件上传</el-button>
        <el-button type="primary" plain @click="handleCreateFoler"
          >创建目录</el-button
        >
      </template>
    </ProTable>
    <UploadFile
      ref="uploadFileRef"
      :bucket="(route.params.bucket as string) || ''"
      :object="initParam.prefix || ''"
    />
    <CreateFolder
      ref="createFolderRef"
      :folderListStr="initParam.prefix"
      :bucket="initParam.bucket ?? ''"
      @onFolderCreated="handleFolderCreated"
    />
    <Detail ref="detailRef" :bucket="initParam.bucket" />
  </div>
</template>
<script setup lang="tsx">
import ProTable from "@/components/ProTable/index.vue";
import UploadFile from "./components/UploadFile/index.vue";
import { getObject } from "@/api/modules/object";
import { reactive, ref } from "vue";
import { useRoute } from "vue-router";
import { formatFileSize } from "../../utils";
import SearchForm from "./components/SearchForm/index.vue";
import CreateFolder from "./components/CreateFolder/index.vue";
import Detail from "./components/Detail/index.vue";
const route = useRoute();
const searchForm = ref();
const initParam = reactive({
  bucket: route?.params?.bucket as string,
  pageSize: 100,
  prefix: "",
});
const uploadFileRef = ref();
const createFolderRef = ref();
const proTableRef = ref();
const detailRef = ref();
const columns = reactive([
  {
    prop: "path",
    label: "文件名",
    align: "left",
    render: (scope: Record<string, any>) => {
      return (
        <el-space
          class={scope.row.isDir ? "object-folder-cursor" : ""}
          onClick={() => handleClickFolder(scope.row)}
        >
          {scope.row.isDir && (
            <svg
              width="24"
              class={
                scope.row.isDir
                  ? "object-folder object-folder-cursor"
                  : "object-folder"
              }
              height="24"
              viewBox="0 0 24 24"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
            >
              <path
                d="M10 4H4C2.9 4 2.01 4.9 2.01 6L2 18C2 19.1 2.9 20 4 20H20C21.1 20 22 19.1 22 18V8C22 6.9 21.1 6 20 6H12L10 4Z"
                fill="#f9d86a"
              />
            </svg>
          )}
          {!scope.row.isDir && (
            <el-icon style={{ fontSize: "20px" }}>
              <Document />
            </el-icon>
          )}
          <span
            class={scope.row.isDir ? "object-folder-text" : ""}
          >{`${scope?.row?.path}`}</span>
        </el-space>
      );
    },
  },
  {
    prop: "size",
    label: "大小",
    render: (scope: Record<string, any>) => {
      return scope.row.isDir ? "--" : formatFileSize(scope.row.size);
    },
  },
  {
    label: "更新时间",
    prop: "lastModified",
  },
  {
    label: "操作",
    prop: "action",
    width: 140,
    render: (scope: any) => {
      return (
        <el-space>
          {!scope.row.isDir && (
            <el-link type="primary" onClick={() => handleShowDetail(scope.row)}>
              详情
            </el-link>
          )}
          <el-link type="danger">删除</el-link>
        </el-space>
      );
    },
  },
]);
const dataCallback = (val: Record<string, any>) => {
  const list = val?.records || [];
  list.forEach((item: Record<string, any>, index: number) => {
    item.fullPath = item.path;
    item.path = item.path.replace(initParam.prefix, "");
  });

  for (let i = 0; i < list.length; i++) {
    if (list[i].fullPath === initParam.prefix) {
      list.splice(i, 1);
      i--;
    }
  }

  list.sort(
    (a: Record<string, any>, b: Record<string, any>) =>
      Number(b.isDir) - Number(a.isDir),
  );
  return list;
};

const handleUploadFile = () => {
  uploadFileRef.value.showDrawer();
};
const handleClickFolder = (row: Record<string, any>) => {
  if (!row.isDir) {
    return;
  }
  initParam.prefix = initParam.prefix += row.path;
  searchForm.value.addFolder(row);
};
const handlSearchFormFolderClick = (folder: Record<string, any>) => {
  initParam.prefix = folder.fullPath;
};

const handleCreateFoler = () => {
  createFolderRef.value.showDrawer();
};

const handleFolderCreated = () => {
  proTableRef.value?.getTableList();
};
const handleShowDetail = (record: any) => {
  detailRef.value.showDrawer({
    ...record,
    bucket: initParam.bucket,
  });
};
</script>

<style lang="scss">
.g-object-list {
  .object-folder {
    color: #f9d86a !important;
    svg {
      color: #f9d86a;
    }
  }
  .object-folder-cursor {
    cursor: pointer;
    .object-folder-text {
      color: var(--el-color-primary);
    }
  }
}
</style>
