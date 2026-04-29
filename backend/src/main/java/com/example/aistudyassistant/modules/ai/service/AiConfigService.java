package com.example.aistudyassistant.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.mapper.AiModelConfigMapper;
import com.example.aistudyassistant.modules.admin.dto.AiModelConfigRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AiConfigService {

    private final AiModelConfigMapper aiModelConfigMapper;
    private final AiGatewayClient aiGatewayClient;

    public AiConfigService(AiModelConfigMapper aiModelConfigMapper, AiGatewayClient aiGatewayClient) {
        this.aiModelConfigMapper = aiModelConfigMapper;
        this.aiGatewayClient = aiGatewayClient;
    }

    public List<AiModelConfig> listAll() {
        return aiModelConfigMapper.selectList(new LambdaQueryWrapper<AiModelConfig>()
                .orderByDesc(AiModelConfig::getEnabled)
                .orderByDesc(AiModelConfig::getUpdateTime));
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
        config.setTemperature(request.getTemperature());
        config.setMaxTokens(request.getMaxTokens());
        config.setEnabled(request.getEnabled());
        config.setRemark(request.getRemark());
        if (request.getId() == null) {
            aiModelConfigMapper.insert(config);
        } else {
            config.setId(request.getId());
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
        String result = aiGatewayClient.chat(config, "你是一个测试助手，只需简短回复连接成功。", "请回复：连接成功");
        return "测试成功：" + result;
    }

    private void disableAll() {
        List<AiModelConfig> configs = aiModelConfigMapper.selectList(null);
        for (AiModelConfig item : configs) {
            item.setEnabled(0);
            aiModelConfigMapper.updateById(item);
        }
    }
}
