<script setup lang="ts">
import {ref} from "vue"
import ProDrawer from "@/components/ProDrawer/index.vue"
import {calcMD5} from "../../../../utils";
import {uploadInit,getUploadFileURL} from "@/api/modules/upload.ts"
import {mergeFileChunk} from "../../../../api/modules/upload.ts";
const isShow = ref(true);
const showDrawer=()=>{
  isShow.value = true
}
let uploadFile = null;
const handleFileChange=(e:any)=>{
  uploadFile = e.currentTarget?.files?.[0]

}
const upload=async ()=>{
  if(!uploadFile) return ;
  const md5 = await calcMD5(uploadFile)

  const chunkSize = 10 * 1024 * 1024
  const totalChunks = Math.ceil(uploadFile.size / chunkSize)
  console.log(totalChunks,md5)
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
    <input type="file" @change="handleFileChange"/>
    <el-button type="success" @click="upload">开始上传</el-button>
  </ProDrawer>
</template>

<style scoped lang="scss">

</style>