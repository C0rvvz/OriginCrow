import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

// En desarrollo, /api se reenvía al API Gateway: así el navegador no necesita CORS
// y la tienda funciona igual detrás del túnel de Cloudflare (Parte 6).
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const gateway = env.VITE_API_PROXY || 'http://localhost:8080'
  return {
    plugins: [react()],
    server: {
      proxy: { '/api': { target: gateway, changeOrigin: true } }
    },
    preview: {
      proxy: { '/api': { target: gateway, changeOrigin: true } }
    }
  }
})
