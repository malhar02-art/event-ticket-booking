import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwind from '@tailwindcss/vite'

const proxy = { '/api': 'http://localhost:8080' }
export default defineConfig({
  plugins: [react(), tailwind()],
  server: { proxy },
  preview: { proxy },
  test: { environment: 'jsdom', setupFiles: './src/setup.js' },
})
