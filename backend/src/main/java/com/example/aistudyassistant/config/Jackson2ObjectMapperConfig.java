package com.example.aistudyassistant.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 补回 Jackson 2 的 {@link ObjectMapper} Bean。
 *
 * <p>Spring Boot 4 的 Web 层已切换到 Jackson 3（{@code tools.jackson}），不再自动配置
 * Jackson 2 的 ObjectMapper；而项目中有 20 余处业务代码直接使用 Jackson 2 API 做 JSON
 * 读写（学习记录元数据、AI 返回解析、鉴权失败响应等），因此显式声明该 Bean。
 *
 * <p>这里的特性开关刻意与 Spring Boot 3 的默认值保持一致，避免升级后 JSON 行为发生变化：
 * 注册 JavaTimeModule 并关闭时间戳输出，使 {@code LocalDateTime} 仍序列化为 ISO-8601 字符串；
 * 关闭未知字段报错，保持反序列化的宽容度。
 */
@Configuration
public class Jackson2ObjectMapperConfig {

    @Bean
    public ObjectMapper jackson2ObjectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }
}
