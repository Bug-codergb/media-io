import { type ConfigEnv, defineConfig, loadEnv, type UserConfig } from "vite";
import { resolve } from "path";
import { createVitePlugins } from "./build/plugins";
import { wrapperEnv } from "./build/getEnv";
import { createProxy } from "./build/proxy.js";

export default defineConfig(({ mode }: ConfigEnv): UserConfig => {
  const root = process.cwd();
  const env = loadEnv(mode, root);
  const viteEnv = wrapperEnv(env);

  return {
    devtools: {
      // Remove this `apply` property to enable devtools for build as well
      apply: "serve",
    },
    resolve: {
      alias: {
        "@": resolve(__dirname, "./src"),
      },
    },
    css: {
      preprocessorOptions: {
        scss: {
          additionalData: `@use "@/styles/var";`,
        },
      },
    },
    server: {
      host: "0.0.0.0",
      port: viteEnv.VITE_PORT,
      open: viteEnv.VITE_OPEN,
      cors: true,
      // Load proxy configuration from .env.development
      proxy: createProxy(viteEnv.VITE_PROXY),
    },
    plugins: createVitePlugins(viteEnv),
    optimizeDeps: {
      include: ["monaco-editor"],
    },
  };
});
