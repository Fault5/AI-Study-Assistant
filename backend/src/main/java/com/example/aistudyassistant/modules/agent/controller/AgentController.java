package com.example.aistudyassistant.modules.agent.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.agent.dto.AgentChatRequest;
import com.example.aistudyassistant.modules.agent.dto.AgentChatResponse;
import com.example.aistudyassistant.modules.agent.service.StudyAgentService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final StudyAgentService studyAgentService;

    public AgentController(StudyAgentService studyAgentService) {
        this.studyAgentService = studyAgentService;
    }

    @PostMapping("/chat")
    public ApiResponse<AgentChatResponse> chat(Authentication authentication,
                                               @Valid @RequestBody AgentChatRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyAgentService.chat(loginUser.getUserId(), request));
    }
}
