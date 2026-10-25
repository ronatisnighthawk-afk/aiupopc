import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

/**
 * 对外推广的独立平台（ai.aiupopc.cn）：AI 办公 + Token 超市。
 * 与园区版门户共用页面和组件，构建时把站点配置换成平台自己的（src/platform/site.ts），
 * 入口、路由、页头页脚和首页单独写在 src/platform 下。产物在 dist-platform。
 */
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: [
      // 共用页面里 import 的站点配置，换成平台版（平台版在内部按相对路径继承门户的配置）
      { find: /^@\/config\/site$/, replacement: fileURLToPath(new URL('./src/platform/site.ts', import.meta.url)) },
      { find: '@', replacement: fileURLToPath(new URL('./src', import.meta.url)) }
    ]
  },
  server: {
    port: 5174,
    proxy: {
      '/prod-api': {
        target: 'http://localhost:8082',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist-platform',
    chunkSizeWarningLimit: 1500,
    rollupOptions: {
      input: fileURLToPath(new URL('./platform.html', import.meta.url))
    }
  }
});
