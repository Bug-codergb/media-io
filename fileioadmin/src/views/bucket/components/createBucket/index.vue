<script setup lang="ts">
import ProDrawer from "@/components/ProDrawer/index.vue"
import {ref,defineExpose,reactive,defineEmits} from "vue";
import { createBucket} from "@/api/modules/bucket.ts"
import {ElMessage} from "element-plus";
const isShow = ref(false);
const formRef = ref(null)
const formData = reactive({
  name:"",
  isPublic:true
})
const emit = defineEmits(['success'])
const rules={
  name:[
    { required: true, message: '桶名称不能为空', trigger: 'blur' },
    {
      pattern: /^[a-z0-9]([a-z0-9-]|(?<!\.)\.){1,61}[a-z0-9]$/,
      message: '请输入正确的桶名称',
      trigger: ['blur']
    }
  ],
  isPublic:[
    { required: true, message: '属性不能为空', trigger: 'change' },
  ]
}
const showDrawer=()=>{
  isShow.value = true;
}
const handleCancel=()=>{
  formRef.value.resetFields();
}
const handleConfirm=()=>{
  formRef.value.validate(async (e)=>{
    if(e){
      const res = await createBucket({
        bucket:formData.name,
        isPublic:formData.isPublic,
      })
      if(res.code === 200){
        ElMessage.success("创建成功")
        emit("success")
        isShow.value = false;
        formRef.value.resetFields();
      }

    }
  })
}
defineExpose({
  showDrawer
})
</script>

<template>
  <ProDrawer  v-model="isShow" title="创建桶" @confirm="handleConfirm" @cancal="handleCancel">
    <div class="tip">桶名只能是小写字母、数字、-、.；首尾为字母或数字，不能连续出现点，不能 .- / -.，长度3~63</div>
    <el-form label-position="right" label-width="80" ref="formRef" :rules="rules" :model="formData">
      <el-form-item label="桶名称" prop="name">
        <el-input v-model="formData.name"  placeholder="请输入桶名称"/>
      </el-form-item>
      <el-form-item label="属性" prop="isPublic">
        <el-radio-group v-model="formData.isPublic">
          <el-radio :value="true">公开</el-radio>
          <el-radio :value="false">私有</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
  </ProDrawer>
</template>

<style scoped lang="scss">
.tip{
  font-size: 14px;
  color:#a9abb1;
  margin:0 0 18px 10px;
}
</style>