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
import { getBuckets} from "@/api/modules/bucket"
import { reactive ,ref} from "vue"
import dayjs from "dayjs";
const proTableRef = ref();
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
      return dayjs(scope.createTime).format("YYYY-MM-DD HH:mm:ss")
    }
  },
  {
    label:"操作",
    prop:"operation",
    width:140,
    render:()=>{
      return <el-link type="danger">删除</el-link>
    }
  }
])
const createBucketRef = ref()
const handleCreateBucket=()=>{
  createBucketRef.value.showDrawer();
}
const handleSuccess=()=>{
  proTableRef.value?.getTableList();
}
</script>

<style scoped lang="scss">

</style>