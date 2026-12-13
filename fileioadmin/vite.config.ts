import { type ConfigEnv, defineConfig, loadEnv, type UserConfig } from "vite";
import { resolve } from "path";
import { createVitePlugins } from "./build/plugins";
import { wrapperEnv } from "./build/getEnv";
export default defineConfig(({ mode }: ConfigEnv):UserConfig=>{
  const root = process.cwd();
  const env = loadEnv(mode, root);
  const viteEnv = wrapperEnv(env);

  return {
    devtools: {
      // Remove this `apply` property to enable devtools for build as well
      apply: 'serve',
    },
    resolve: {
      alias: {
        "@": resolve(__dirname, "./src")
      },
    },
    css: {
      preprocessorOptions: {
        scss: {
          additionalData: `@use "@/styles/var";`
        }
      }
    },
    plugins:  createVitePlugins(viteEnv)
  }
})
