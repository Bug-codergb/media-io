<template>
  <div class="table-box">
    <ProTable
        ref="proTableRef"
        :requestApi="getBuckets"
        :columns="columns">
      <template #toolButton>
        <el-button type="primary" @click="handleCreateBucket">创建桶</el-button>
      </template>
    </ProTable>
    <CreateBucket ref="createBucketRef" @success="handleSuccess"/>
  </div>
</template>
<script setup lang="tsx">
import ProTable from "@/components/ProTable/index.vue";
import CreateBucket from "./components/createBucket/index.vue"
import { getBuckets,deleteBucket} from "@/api/modules/bucket"
import { reactive ,ref} from "vue"
import { useRouter } from "vue-router"
import dayjs from "dayjs";
import {ElMessage, ElMessageBox} from "element-plus";
const proTableRef = ref();
const router = useRouter();
const columns=reactive([
  {
    prop:"name",
    label:"名称"
  },
  {
    prop:"access",
    label:"属性"
  },
  {
    label:"创建时间",
    prop:"creationDate",
    render:(scope)=>{
      return dayjs(scope.row.creationDate).format("YYYY-MM-DD HH:mm:ss")
    }
  },
  {
    label:"操作",
    prop:"operation",
    width:140,
    render:(scope)=>{
      return <el-space>
        <el-link type="primary" onClick={()=>handleDetail(scope.row)}>详情</el-link>
        <el-link type="danger" onClick={() => handleDelete(scope.row)}>删除</el-link>
      </el-space>
    }
  }
])
const createBucketRef = ref()
const handleCreateBucket = () =>{
  createBucketRef.value.showDrawer();
}
const handleSuccess=()=>{
  proTableRef.value?.getTableList();
}
const handleDelete=(scope)=>{

  ElMessageBox.confirm("确认删除么","提示",{
    confirmButtonText:"确认",
    cancelButtonText:"取消",
    type:"warning",
    callback:async (action)=>{
      if(action === 'confirm'){
        const res = await deleteBucket(scope.name);
       if(res.code === 200){
         ElMessage.success("删除成功");
         handleSuccess()
       }
      }
    }
  })
}
const handleDetail=(row)=>{
  router.push({
    path: `/bucket/${row.name}/object`,
  })
}
</script>

<style scoped lang="scss">

</style>