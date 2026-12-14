<script setup lang="ts">
import {ref} from "vue"
import ProDrawer from "@/components/ProDrawer/index.vue"
import {calcMD5,formatFileSize} from "../../../../utils";
import {uploadInit,getUploadFileURL} from "@/api/modules/upload.ts"
import {mergeFileChunk} from "../../../../api/modules/upload.ts";
import {ElMessage} from "element-plus";
const isShow = ref(true);
const fileInputRef = ref()
const tableData = ref([])
const showDrawer=()=>{
  isShow.value = true
}
let uploadFile = null;
const getFileKey = (f: File) => `${f.name}|${f.size}|${f.lastModified}${f.type}`
const handleFileChange=(e:any)=>{
  try {
    const fileList = (e.currentTarget as HTMLInputElement).files
    if (!fileList) return
    for (const file of fileList) {
      const key = getFileKey(file)
      const exist = tableData.value.some(it => getFileKey(it) === key)
      if (!exist) {
        tableData.value.push(file)
      }else{
        ElMessage.warning("文件已选择!")
      }
    }
  } catch (err) {
    console.error(err)
  }
}
const selectUploadFile=()=>{
  fileInputRef.value.click()
}
const handleDelete=(row,index)=>{
  tableData.value.splice(index,1);
}

const startUpload=async ()=>{
  if(tableData?.value?.length<1) {
    ElMessage.closeAll()
    ElMessage.warning("请选择文件")
    return
  }
  const md5 = await calcMD5(uploadFile)

  const chunkSize = 10 * 1024 * 1024
  const totalChunks = Math.ceil(uploadFile.size / chunkSize)

  const res = await uploadInit({
    bucket:"test-public",
    fileName:uploadFile.name,
    fileMd5:md5,
    fileSize:uploadFile.size,
    chunkSize
  })

  const { uploadedChunks, finished } = res.data

  if (finished) {
    alert('文件已存在，秒传成功！')
    return
  }

  const missing = Array.from({ length: totalChunks }, (_, i) => i)
      .filter(i => !uploadedChunks.includes(i))

  const queue = [...missing]
  const workers = Array.from({ length: 4 }, async () => {
    while (queue.length > 0) {
      const chunkNumber = queue.shift()
      const start = chunkNumber * chunkSize
      const end = Math.min(start + chunkSize, uploadFile.size)
      const chunk = uploadFile.slice(start, end)

      // 获取预签名 URL
      const urlRes = await getUploadFileURL({ bucket: 'test-public', fileMd5: md5, chunkNumber });

      // 直传 MinIO
      await fetch(urlRes.data.uploadUrl, {
        method: 'PUT',
        body: chunk
      })

      console.log(`分片 ${chunkNumber} 上传完成`)
    }
  })

  await Promise.all(workers)

  const mergeRes = await mergeFileChunk({
    bucket: 'test-public',
    fileMd5: md5,
    fileName: uploadFile.name,
    totalChunks
  })
  console.log(mergeRes.data);
}
defineExpose({
  showDrawer
})
</script>

<template>
  <ProDrawer v-model="isShow" title="文件上传" width="40%">
    <div>

    </div>
    <div class="control-btn">
      <div class="select-file-container">
        <input class="select-file-input" ref="fileInputRef" type="file" title="" @change="handleFileChange"/>
        <el-space>
          <el-button type="primary" @click="selectUploadFile">
            选择文件
          </el-button>
          <span class="file-count-tip">共计{{tableData.length}}个文件</span>
        </el-space>
      </div>
      <el-button type="success" @click="startUpload">开始上传</el-button>
    </div>
    <el-table :data="tableData">
      <el-table-column prop="name" label="文件名称" width="260">
        <template #default="scope">
          <div class="mle">{{scope.row.name}}</div>
        </template>
      </el-table-column>
      <el-table-column prop="size" label="文件大小">
        <template #default="scope">
          {{formatFileSize(scope.row.size)}}
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right">
        <template #default="scope">
          <el-link type="danger" @click="()=>handleDelete(scope.row,scope.$index)">删除</el-link>
        </template>
      </el-table-column>
    </el-table>

  </ProDrawer>
</template>

<style scoped lang="scss">
.control-btn{
  display: flex;
  justify-content: space-between;
  margin:10px 0
}
.select-file-container{
  position: relative;
  overflow: hidden;
  .select-file-input{
    position: absolute;
    cursor: pointer;
    width: 180px;
    display: none;
  }
}
.file-count-tip{
  font-size: 14px;
  color: #606266;
}
</style>