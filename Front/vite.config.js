import { defineConfig, loadEnv } from 'vite'
import path from 'path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const apiBaseUrl = env.VITE_API_BASE_URL

  return {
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
        '/api': {
          target: apiBaseUrl,
          changeOrigin: true,
        },
        // '/api/users': { target: apiBaseUrl, changeOrigin: true },
        // '/api/auth': { target: apiBaseUrl, changeOrigin: true },
        // '/api/ticketing': { target: apiBaseUrl, changeOrigin: true },
        // '/api/swap': { target: apiBaseUrl, changeOrigin: true },
        // '/api/payments': { target: apiBaseUrl, changeOrigin: true },
        // '/api/queue': { target: apiBaseUrl, changeOrigin: true },
        // '/api/realTime': { target: apiBaseUrl, changeOrigin: true },
        // '/api/reservations': { target: apiBaseUrl, changeOrigin: true },
      },
    },
  }
})
