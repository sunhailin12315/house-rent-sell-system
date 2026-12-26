import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 开发代理：/api/** → http://localhost:8080/**（去 /api 前缀，后端无 context-path）
// /profile/** → 8080（房源图片直连后端静态映射，house-web 未配、门户必须配）
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3001,
    host: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/profile': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    chunkSizeWarningLimit: 1024,
    rollupOptions: {
      output: {
        manualChunks: {
          'react-vendor': ['react', 'react-dom', 'react-router-dom'],
          'utils-vendor': ['axios', 'dayjs']
        }
      }
    }
  }
})