<template>
  <div class="home card">
    <div id="mse"></div>
  </div>
</template>

<script setup lang="ts" name="home">
import Player from "xgplayer";
import { onMounted } from "vue";
import "xgplayer/dist/index.min.css";
import HlsJsPlugin from "xgplayer-hls.js";
onMounted(() => {
  let player = new Player({
    id: "mse",
    url: "http://localhost:7877/dev/video-hls/hls/1111/480p/index.m3u8?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=admin%2F20261219%2Fus-east-1%2Fs3%2Faws4_request&X-Amz-Date=20261219T114642Z&X-Amz-Expires=3600&X-Amz-SignedHeaders=host&X-Amz-Signature=dc31752c44fff4981522c28d49902f634a39bb36e07a46dc048c550c3e6cfba2",
    height: "100%",
    width: "100%",
    plugins: [HlsJsPlugin],
    hlsJsPlugin: {},
  });
});
</script>

<style scoped lang="scss">
@use "./index";
#mse {
  width: 100%;
  height: 400px;
  background-color: pink;
}
</style>
