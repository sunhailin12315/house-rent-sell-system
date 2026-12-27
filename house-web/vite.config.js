import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 开发代理：/api/** → http://localhost:8080/**（去掉 /api 前缀，后端无 context-path）
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    host: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      // 上传文件静态资源（/profile/** → 后端 ./upload 映射）；缺了它上传的图片在 dev 下必坏
      '/profile': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      // 原生 WebSocket（STOMP over WS，无 SockJS）
      '/ws': {
        target: 'http://localhost:8080',
        ws: true,
        changeOrigin: true
      }
    }
  },
  build: {
    // 分包策略：把体积大的第三方库拆成独立 chunk，利于浏览器并行加载与长期缓存
    chunkSizeWarningLimit: 1024,
    rollupOptions: {
      output: {
        manualChunks: {
          'react-vendor': ['react', 'react-dom', 'react-router-dom'],
          'antd-vendor': ['antd', '@ant-design/icons'],
          'echarts-vendor': ['echarts', 'echarts-for-react'],
          'utils-vendor': ['axios', 'dayjs']
        }
      }
    }
  }
})