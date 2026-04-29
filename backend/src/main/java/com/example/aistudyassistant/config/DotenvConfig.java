package com.example.aistudyassistant.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;

import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 在 Spring 上下文初始化前加载 backend/.env 文件，
 * 将其中的键值对注入到 Spring Environment 和 System 环境变量中，
 * 使 application.yml 中的 ${VAR:default} 占位符能够正确解析。
 */
public class DotenvConfig implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String ENV_FILE_NAME = ".env";

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        ConfigurableEnvironment environment = applicationContext.getEnvironment();

        // backend/.env 位于 user.dir 目录下
        String userDir = System.getProperty("user.dir");

        try {
            Dotenv dotenv = Dotenv.configure()
                    .directory(userDir)
                    .filename(ENV_FILE_NAME)
                    .ignoreIfMissing()
                    .load();

            Map<String, Object> envVars = new HashMap<>();
            dotenv.entries().forEach(entry -> {
                String key = entry.getKey();
                String value = entry.getValue();
                envVars.put(key, value);
                // 同时写入 System 环境变量，确保 native 层也能读到
                if (System.getenv(key) == null) {
                    System.setProperty(key, value);
                }
            });

            if (!envVars.isEmpty()) {
                PropertySource<?> propertySource = new MapPropertySource("dotenv", envVars);
                // 放在最后，这样用户显式设置的 env var（操作系统层）优先级更高
                environment.getPropertySources().addLast(propertySource);
            }
        } catch (Exception e) {
            // 加载失败不影响启动，只记录日志
            System.err.println("[DotenvConfig] 加载 " + userDir + "/" + ENV_FILE_NAME + " 失败: " + e.getMessage());
        }
    }
}
