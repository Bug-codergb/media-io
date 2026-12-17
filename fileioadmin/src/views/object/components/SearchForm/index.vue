<template>
  <div class="search-form-container">
    <el-space class="root-folder">
      <div
        :class="{ folder: true, 'root-folder-text': folderList.length === 0 }"
        @click="handleFolderClick({ fullPath: '/', displayName: '根目录' }, -1)"
      >
        根目录/
      </div>
    </el-space>
    <div
      v-for="(folder, index) in folderList"
      :key="folder.fullPath"
      :class="{ folder: true, lastFolder: index === folderList.length - 1 }"
      @click="handleFolderClick(folder, index)"
    >
      {{ folder.displayName }}/
    </div>
  </div>
</template>
<script setup lang="tsx">
import { ref, defineEmits } from "vue";
const emits = defineEmits(["onFolderClick"]);
const folderList = ref<Record<string, any>[]>([]);
/*function getLastDirName(path: string): string {
  const trimmed = path.replace(/\/+$/, "");
  const match = trimmed.match(/[^/]+$/);
  return match ? match[0] : "";
}*/
const addFolder = (folder: Record<string, any>) => {
  folderList.value.push({
    fullPath: folder.fullPath,
    displayName: folder.name,
  });
};

const handleFolderClick = (folder: Record<string, any>, _index: number) => {
  if (folder.displayName === "根目录") {
    folderList.value = [];
    emits("onFolderClick", { fullPath: "", displayName: "根目录" });
  }
  if (_index === folderList.value.length - 1) {
    return;
  }
  const index = folderList.value.findIndex(
    (f) => f.fullPath === folder.fullPath,
  );
  if (index !== -1) {
    folderList.value.splice(index + 1);
  }
  emits("onFolderClick", folder);
};
defineExpose({
  addFolder,
});
</script>
<style scoped>
.search-form-container {
  display: flex;
  align-items: center;
  gap: 5px;
  .folder {
    background-color: var(--el-color-primary-light-8);
    color: var(--el-color-primary);
    border-radius: 4px;
    padding: 2px 6px;
    font-size: 14px;
    cursor: pointer;
  }
  .root-folder {
    font-size: 14px;
  }
  .root-folder-text {
    color: #333;
    background-color: transparent;
    padding-right: 0px;
    cursor: text;
  }
  .lastFolder {
    color: #333;
    background-color: transparent;
    cursor: not-allowed;
  }
}
</style>
