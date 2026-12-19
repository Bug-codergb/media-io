<template>
  <div>
    <ProDrawer
      v-model="isShow"
      title="创建目录"
      width="30%"
      @confirm="handleConfirm"
    >
      <el-form
        :model="formData"
        label-width="80px"
        :rules="rules"
        ref="formRef"
      >
        <el-form-item label="目录名称" prop="folderName">
          <el-input
            v-model="formData.folderName"
            placeholder="请输入目录名称"
          />
        </el-form-item>
      </el-form>
    </ProDrawer>
  </div>
</template>
<script setup lang="tsx">
import ProDrawer from "@/components/ProDrawer/index.vue";
import { createFolder } from "@/api/modules/folder";
import { ref, reactive } from "vue";
import { ElMessage } from "element-plus";
const props = defineProps({
  folderListStr: {
    type: String,
    default: "",
  },
  bucket: {
    type: String,
    default: "",
  },
});
const emits = defineEmits(["onFolderCreated"]);
const isShow = ref(false);
const rules = reactive({
  folderName: [
    { required: true, message: "请输入目录名称", trigger: "blur" },
    {
      pattern: /^[^/\\:*?"<>|]+$/,
      message: "目录名称不能包含特殊字符",
      trigger: "blur",
    },
  ],
});
const formData = reactive({
  folderName: "",
});
const formRef = ref();
const showDrawer = () => {
  isShow.value = true;
};

const handleConfirm = () => {
  formRef.value.validate(async (valid: boolean) => {
    if (valid) {
      const folerName = formData.folderName.endsWith("/")
        ? formData.folderName
        : formData.folderName + "/";
      const res = await createFolder({
        bucket: props.bucket,
        folderName: `${props.folderListStr}${folerName}`,
      });
      if (res.code === 200) {
        ElMessage.success("创建目录成功");
      } else {
        ElMessage.error(res.msg || "创建目录失败");
      }
      formRef.value.resetFields();
      isShow.value = false; // 关闭抽屉
      emits("onFolderCreated");
    }
  });
};
defineExpose({ showDrawer });
</script>
