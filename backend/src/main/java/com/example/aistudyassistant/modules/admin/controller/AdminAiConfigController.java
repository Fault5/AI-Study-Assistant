package com.example.aistudyassistant.modules.admin.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.admin.dto.AiConfigTestRequest;
import com.example.aistudyassistant.modules.admin.dto.AiModelConfigRequest;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.entity.AiConfigTestConverter;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai-config")
public class AdminAiConfigController {

    private final AiConfigService aiConfigService;

    public AdminAiConfigController(AiConfigService aiConfigService) {
        this.aiConfigService = aiConfigService;
    }

    @GetMapping
    public ApiResponse<List<AiModelConfig>> list() {
        return ApiResponse.success(aiConfigService.listAll());
    }

    @PostMapping
    public ApiResponse<Void> save(@Valid @RequestBody AiModelConfigRequest request) {
        aiConfigService.save(request);
        return ApiResponse.success("保存成功", null);
    }

    @PostMapping("/{id}/enable")
    public ApiResponse<Void> enable(@PathVariable Long id) {
        aiConfigService.enable(id);
        return ApiResponse.success("启用成功", null);
    }

    @GetMapping("/{id}/test")
    public ApiResponse<String> test(@PathVariable Long id) {
        return ApiResponse.success(aiConfigService.testConnection(id));
    }

    @PostMapping("/test")
    public ApiResponse<String> testByPayload(@RequestBody AiConfigTestRequest request) {
        AiModelConfig config = AiConfigTestConverter.from(
                request.getName(),
                request.getProvider(),
                request.getBaseUrl(),
                request.getApiKey(),
                request.getModelName(),
                request.getTemperature(),
                request.getMaxTokens()
        );
        return ApiResponse.success(aiConfigService.testConnection(config));
    }
}
