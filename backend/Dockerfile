FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# 时区
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    echo "Asia/Shanghai" > /etc/timezone

# 创建非 root 用户
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# 直接复制 jar 包
COPY ai-study-assistant-0.0.1-SNAPSHOT.jar app.jar

# 创建上传目录并设置权限
RUN mkdir -p /app/uploads && chown -R appuser:appgroup /app

# 切换到非 root 用户
USER appuser

EXPOSE 8080

ENTRYPOINT ["java", \
    "-Xms256m", "-Xmx512m", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
