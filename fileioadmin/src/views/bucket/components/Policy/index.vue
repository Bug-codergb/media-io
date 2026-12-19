<template>
  <div>
    <ProDrawer v-model="isShow" title="策略" width="40%">
      <div
        ref="editorRef"
        style="width: 100%; height: 420px; border: 1px solid #ccc"
      ></div>
    </ProDrawer>
  </div>
</template>
<script setup lang="tsx">
import { ref, defineExpose, nextTick } from "vue";
import * as monaco from "monaco-editor";

import { getBucket } from "@/api/modules/policy";
import ProDrawer from "@/components/ProDrawer/index.vue";
import editorWorker from "monaco-editor/editor/editor.worker?worker";
import jsonWorker from "monaco-editor/language/json/json.worker?worker";
self.MonacoEnvironment = {
  getWorker(_workerId, label) {
    if (label === "json") return new jsonWorker();
    return new editorWorker();
  },
};

const editorRef = ref(null);
const editor = ref<monaco.editor.IStandaloneCodeEditor | null>(null);

const isShow = ref(false);
const showDrawer = async (record: any) => {
  isShow.value = true;
  let policy: string = "";
  try {
    const res = await getBucket({ bucket: record.name });
    if (res.code === 200) {
      policy = res.data as string;
    }
  } catch (_e) {
  } finally {
    nextTick(() => {
      initMonaco(policy);
    });
  }
};
function initMonaco(_policy: string) {
  const policyObj = _policy ? JSON.parse(_policy) : null;
  // 后端返回的 JSON 先在前端美化，再交给编辑器
  const policy = policyObj ? JSON.stringify(policyObj, null, 2) : "";
  monaco.json.jsonDefaults.setDiagnosticsOptions({
    validate: true,
    allowComments: false,
    schemas: [
      {
        uri: "https://example.com/schemas/bucket-policy.json",
        fileMatch: ["bucket-policy.json"],
        schema: "",
      },
    ],
  });
  if (!editorRef.value) return;

  const defaultPolicy =
    policy || JSON.stringify({ Version: "2012-10-17", Statement: [] }, null, 2);

  editor.value = monaco.editor.create(editorRef.value, {
    value: defaultPolicy,
    language: "json",
    automaticLayout: true,
    theme: "vs",
    readOnly: true,
    formatOnPaste: true,
    formatOnType: true,
    minimap: { enabled: false },
  });

  editor.value?.getAction("editor.action.formatDocument")?.run();
}

defineExpose({
  showDrawer,
});
</script>
