# ====== 阶段1: 构建 ======
FROM node:20-alpine AS build
WORKDIR /app

# 先复制 package.json，利用 Docker 缓存
COPY package.json package-lock.json* ./
RUN npm install

# 复制源码并构建
COPY . .
RUN npm run build

# ====== 阶段2: Nginx 运行 ======
FROM nginx:1.25-alpine

# 时区
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime

# 复制构建产物
COPY --from=build /app/dist /usr/share/nginx/html

# 复制 Nginx 配置
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 创建上传文件挂载目录
RUN mkdir -p /usr/share/nginx/uploads

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
