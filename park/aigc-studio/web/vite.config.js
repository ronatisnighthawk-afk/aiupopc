import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
  },
  server: {
    port: 5180,
    proxy: {
      '/api': 'http://127.0.0.1:8800',
      '/auth': 'http://127.0.0.1:8800',
      '/files': 'http://127.0.0.1:8800'
    }
  },
  build: { chunkSizeWarningLimit: 1500 }
});
