import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// const proxy = { '/api': 'http://127.0.0.1:8080' }
const proxy = {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: '0.0.0.0',
    proxy
  },
  preview: { proxy },
})
