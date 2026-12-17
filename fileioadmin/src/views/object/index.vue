<template>
  <div class="table-box g-object-list">
    <ProTable
        ref="proTable"
        :requestApi="getObject"
        :dataCallback="dataCallback"
        :columns="columns"
        :initParam="initParam">
      <template #toolButton>
        <el-button type="primary" @click="handleUploadFile">文件上传</el-button>
      </template>
    </ProTable>
    <UploadFile ref="uploadFileRef" :bucket="(route.params.bucket as string) || 'test-public'"/>
  </div>
</template>
<script setup lang="tsx">
import ProTable from "@/components/ProTable/index.vue";
import UploadFile from "./components/UploadFile/index.vue"
import { getObject} from "@/api/modules/object"
import { reactive,ref } from "vue"
import { useRoute } from "vue-router"
import {formatFileSize} from "../../utils";
const route = useRoute()

const initParam=reactive({
  bucket:route?.params?.['bucket'],
  pageSize:100,
})
const uploadFileRef = ref();
const columns=reactive([
  {
    prop:"path",
    label:"文件名",
    align:"left",
    render:(scope)=>{
      return <el-space>
        {scope.row.isDir &&
            <svg width="24" class="object-folder" height="24" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
              <path
                  d="M10 4H4C2.9 4 2.01 4.9 2.01 6L2 18C2 19.1 2.9 20 4 20H20C21.1 20 22 19.1 22 18V8C22 6.9 21.1 6 20 6H12L10 4Z"
                  fill="#f9d86a"/>
            </svg>}
        {(!scope.row.isDir) && <el-icon style={{fontSize:"20px"}}><Document/></el-icon>}
        <span>{`${scope?.row?.path}` }</span>
      </el-space>
    }
  },
  {
    prop: "size",
    label: "大小",
    render: (scope) => {
      return formatFileSize(scope.row.size);
    }
  },
  {
    label:"更新时间",
    prop:"lastModified"
  }
])
const dataCallback=(val:Record<string,any>)=>{
  const list = val?.records||[]
  list.sort((a, b) => Number(b.isDir) - Number(a.isDir));
  return list
}

const handleUploadFile=()=>{
  uploadFileRef.value.showDrawer()
}
</script>

<style lang="scss">
.g-object-list{
  .object-folder{
    color:#f9d86a!important;
    svg{
      color:#f9d86a;
    }
  }
}

</style>