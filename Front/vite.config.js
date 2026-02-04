import { defineConfig } from 'vite'
import path from 'path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
  ],
  define: {
    global: 'globalThis',
  },
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  server: {
    proxy: {
      '/api/users': {target: 'http://localhost:8080',changeOrigin: true},
      '/api/auth': {target: 'http://localhost:8081',changeOrigin: true},
      '/api/ticketing': {target: 'http://localhost:8082',changeOrigin: true},
      '/api/swap': {target: 'http://localhost:8083',changeOrigin: true},
      '/api/payments': {target: 'http://localhost:8084',changeOrigin: true},
      '/api/queue': {target: 'http://localhost:8080',changeOrigin: true},
      '/api/realTime': {target: 'http://localhost:8084',changeOrigin: true},
      '/api/reservation': {target: 'http://localhost:8084',changeOrigin: true},
    },
  },
})
