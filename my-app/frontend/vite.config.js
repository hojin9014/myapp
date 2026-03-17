import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  server: {
    proxy: {
      // 개발 중 브라우저에서는 Vite 서버에 요청하지만,
      // 실제 데이터는 Spring 백엔드(8080)로 전달되도록 프록시를 설정한다.
      '/posts': {
        target: 'http://127.0.0.1:8080',
      },
      '/teams': {
        target: 'http://127.0.0.1:8080',
      },
      '/users': {
        target: 'http://127.0.0.1:8080',
      },
    },
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
})
