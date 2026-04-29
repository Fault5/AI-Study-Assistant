import { defineConfig } from "vite"
import vue from "@vitejs/plugin-vue"
import path from "path"

export default defineConfig({

  plugins: [vue()],

  // 路径别名
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "src")
    }
  },

  server: {
    port: 5173,
    host: "0.0.0.0",
    open: true,

    // 本地开发代理
    proxy: {

      // 后端API代理
      "/api": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true,

        // 如果后端没有 /api 前缀就启用
        // rewrite: (path) => path.replace(/^\/api/, "")
      },

      // 上传文件访问
      "/uploads": {
        target: "http://127.0.0.1:8080",
        changeOrigin: true
      }

    }
  },

  // 打包配置
  build: {

    outDir: "dist",

    assetsDir: "assets",

    sourcemap: false,

    chunkSizeWarningLimit: 1000,

    rollupOptions: {
      output: {

        manualChunks(id) {
          if (id.includes('node_modules')) {
            if (id.includes('element-plus')) return 'vendor-element-plus'
            if (id.includes('vue-router')) return 'vendor-router'
            if (id.includes('pinia')) return 'vendor-pinia'
            if (id.includes('axios')) return 'vendor-axios'
            if (id.includes('/vue/')) return 'vendor-vue'
          }
          if (id.includes('/src/views/admin/')) return 'pages-admin'
          if (id.includes('/src/views/student/')) return 'pages-student'
          if (id.includes('/src/views/teacher/')) return 'pages-teacher'
          if (id.includes('/src/views/auth/')) return 'pages-auth'
          if (id.includes('/src/layouts/')) return 'layouts'
          if (id.includes('/src/api/')) return 'shared-api'
        },

        // JS文件
        entryFileNames: "assets/js/[name]-[hash].js",
        chunkFileNames: "assets/js/[name]-[hash].js",

        // 静态资源
        assetFileNames: ({ name }) => {

          if (!name) return "assets/[name]-[hash][extname]"

          if (/\.(png|jpg|jpeg|gif|svg)$/.test(name)) {
            return "assets/img/[name]-[hash][extname]"
          }

          if (/\.(css)$/.test(name)) {
            return "assets/css/[name]-[hash][extname]"
          }

          return "assets/[name]-[hash][extname]"
        }

      }
    }

  }

})