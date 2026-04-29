package com.example.aistudyassistant.modules.goal.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalUpsertRequest;
import com.example.aistudyassistant.modules.goal.service.LearningGoalService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class LearningGoalController {

    private final LearningGoalService learningGoalService;

    public LearningGoalController(LearningGoalService learningGoalService) {
        this.learningGoalService = learningGoalService;
    }

    @GetMapping("/me")
    public ApiResponse<LearningGoalResponse> getMyGoal(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.getMyGoal(loginUser.getUserId()));
    }

    @PutMapping("/me")
    public ApiResponse<LearningGoalResponse> upsertMyGoal(Authentication authentication,
                                                          @Valid @RequestBody LearningGoalUpsertRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.upsertMyGoal(loginUser.getUserId(), request));
    }
}
