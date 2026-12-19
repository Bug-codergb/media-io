<template>
  <div class="table-box">
    <ProTable
        ref="proTable"
        :requestApi="getUserList"
        :dataCallback="dataCallback"
        :columns="columns"/>
  </div>
</template>
<script setup lang="ts">
import ProTable from "@/components/ProTable/index.vue";
import { getUserList} from "@/api/modules/user"
import { reactive } from "vue"
const columns=reactive([
  {
    prop:"userName",
    label:"用户名"
  },
  {
    prop:"status",
    label:"状态"
  },
  {
    label:"创建时间",
    prop:"creationDate"
  }
])
const dataCallback=(val:Record<string,any>)=>{
  const userList=[];
  const keys = Object.keys(val||{});
  for(const key of keys){
    userList.push({
      ...val[key],
      userName:key
    })
  }
  return userList
}
</script>

<style scoped lang="scss">

</style>