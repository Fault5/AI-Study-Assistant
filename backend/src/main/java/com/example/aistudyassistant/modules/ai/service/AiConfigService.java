package com.example.aistudyassistant.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.mapper.AiModelConfigMapper;
import com.example.aistudyassistant.modules.admin.dto.AiModelConfigRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AiConfigService {

    private static final Logger log = LoggerFactory.getLogger(AiConfigService.class);

    /** 接口出参中已脱敏的 key 以该前缀开头，保存时视为"未修改"，应保留数据库原值 */
    private static final String API_KEY_MASK_PREFIX = "****";

    private final AiModelConfigMapper aiModelConfigMapper;
    private final AiChatClientFactory chatClientFactory;

    public AiConfigService(AiModelConfigMapper aiModelConfigMapper, AiChatClientFactory chatClientFactory) {
        this.aiModelConfigMapper = aiModelConfigMapper;
        this.chatClientFactory = chatClientFactory;
    }

    public List<AiModelConfig> listAll() {
        List<AiModelConfig> configs = aiModelConfigMapper.selectList(new LambdaQueryWrapper<AiModelConfig>()
                .orderByDesc(AiModelConfig::getEnabled)
                .orderByDesc(AiModelConfig::getUpdateTime));
        // 脱敏后再返回，避免 API Key 明文泄露到前端；副本对象不影响数据库
        configs.forEach(this::maskSecrets);
        return configs;
    }

    private void maskSecrets(AiModelConfig config) {
        config.setApiKey(mask(config.getApiKey()));
        config.setEmbeddingApiKey(mask(config.getEmbeddingApiKey()));
    }

    private String mask(String key) {
        if (!StringUtils.hasText(key)) {
            return key;
        }
        return API_KEY_MASK_PREFIX + key.substring(Math.max(0, key.length() - 4));
    }

    private boolean isUnchangedKey(String key) {
        return StringUtils.hasText(key) && key.startsWith(API_KEY_MASK_PREFIX);
    }

    public AiModelConfig getEnabledConfig() {
        AiModelConfig config = aiModelConfigMapper.selectOne(new LambdaQueryWrapper<AiModelConfig>()
                .eq(AiModelConfig::getEnabled, 1)
                .last("limit 1"));
        if (config == null) {
            throw new BusinessException("当前未启用任何AI模型配置");
        }
        return config;
    }

    @Transactional
    public void save(AiModelConfigRequest request) {
        if (request.getEnabled() != null && request.getEnabled() == 1) {
            disableAll();
        }
        AiModelConfig config = new AiModelConfig();
        config.setName(request.getName());
        config.setProvider(request.getProvider());
        config.setBaseUrl(request.getBaseUrl());
        config.setApiKey(request.getApiKey());
        config.setModelName(request.getModelName());
        config.setEmbeddingModel(request.getEmbeddingModel());
        config.setEmbeddingBaseUrl(request.getEmbeddingBaseUrl());
        config.setEmbeddingApiKey(request.getEmbeddingApiKey());
        config.setTemperature(request.getTemperature());
        config.setMaxTokens(request.getMaxTokens());
        config.setEnabled(request.getEnabled());
        config.setRemark(request.getRemark());
        if (request.getId() == null) {
            aiModelConfigMapper.insert(config);
        } else {
            config.setId(request.getId());
            AiModelConfig existing = aiModelConfigMapper.selectById(request.getId());
            if (existing != null) {
                // 前端回显的是脱敏值：未修改的 key 保留数据库原值，避免被掩码串覆盖
                if (isUnchangedKey(request.getApiKey())) {
                    config.setApiKey(existing.getApiKey());
                }
                if (isUnchangedKey(request.getEmbeddingApiKey())) {
                    config.setEmbeddingApiKey(existing.getEmbeddingApiKey());
                }
            }
            aiModelConfigMapper.updateById(config);
        }
    }

    @Transactional
    public void enable(Long id) {
        AiModelConfig config = aiModelConfigMapper.selectById(id);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }
        disableAll();
        config.setEnabled(1);
        aiModelConfigMapper.updateById(config);
    }

    public String testConnection(Long id) {
        AiModelConfig config = aiModelConfigMapper.selectById(id);
        if (config == null) {
            throw new BusinessException(404, "配置不存在");
        }
        return testConnection(config);
    }

    public String testConnection(AiModelConfig config) {
        List<Message> messages = List.of(
                new SystemMessage("你是一个测试助手，只需简短回复连接成功。"),
                new UserMessage("请回复：连接成功"));
        String result;
        try {
            result = chatClientFactory.resolve(config).prompt().messages(messages).call().content();
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            // 连接测试是管理员的排错动作，直接透出底层原因比统一的"服务不可用"更有用
            log.warn("AI 配置连接测试失败，model={}", config.getModelName(), exception);
            throw new BusinessException(502, "测试失败：" + rootCauseMessage(exception));
        }
        if (!StringUtils.hasText(result)) {
            throw new BusinessException(502, "测试失败：AI服务返回内容为空");
        }
        return "测试成功：" + result;
    }

    private String rootCauseMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return StringUtils.hasText(cause.getMessage()) ? cause.getMessage() : cause.getClass().getSimpleName();
    }

    /**
     * 停用所有已启用的配置。
     *
     * <p>必须带 {@code enabled = 1} 条件：不加 WHERE 就是全表更新，会被
     * {@code BlockAttackInnerInterceptor}（防全表更新拦截器）拦截并抛出
     * "Prohibition of table update operation"。语义上也只有已启用的行需要改动。
     */
    private void disableAll() {
        aiModelConfigMapper.update(null, new LambdaUpdateWrapper<AiModelConfig>()
                .eq(AiModelConfig::getEnabled, 1)
                .set(AiModelConfig::getEnabled, 0));
    }
}
