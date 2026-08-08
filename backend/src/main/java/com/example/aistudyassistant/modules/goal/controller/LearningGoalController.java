package com.example.aistudyassistant.modules.goal.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalUpsertRequest;
import com.example.aistudyassistant.modules.goal.service.LearningGoalService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class LearningGoalController {

    private final LearningGoalService learningGoalService;

    public LearningGoalController(LearningGoalService learningGoalService) {
        this.learningGoalService = learningGoalService;
    }

    /** 用户所有 ACTIVE 目标（多目标） */
    @GetMapping
    public ApiResponse<List<LearningGoalResponse>> listMyGoals(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.listMyGoals(loginUser.getUserId()));
    }

    @GetMapping("/me")
    public ApiResponse<LearningGoalResponse> getMyGoal(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.getMyGoal(loginUser.getUserId()));
    }

    /** 创建新目标（多目标，不覆盖已有目标） */
    @PostMapping
    public ApiResponse<LearningGoalResponse> createGoal(Authentication authentication,
                                                        @Valid @RequestBody LearningGoalUpsertRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.upsertMyGoal(loginUser.getUserId(), request));
    }

    /** 兼容旧前端：更新第一个 ACTIVE 目标 */
    @PutMapping("/me")
    public ApiResponse<LearningGoalResponse> upsertMyGoal(Authentication authentication,
                                                          @Valid @RequestBody LearningGoalUpsertRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(learningGoalService.upsertMyGoal(loginUser.getUserId(), request));
    }

    /** 归档目标：status = ACHIEVED / ABANDONED / EXPIRED */
    @PostMapping("/{goalId}/archive")
    public ApiResponse<Void> archiveGoal(Authentication authentication,
                                         @PathVariable Long goalId,
                                         @RequestParam String status) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        learningGoalService.archiveGoal(loginUser.getUserId(), goalId, status);
        return ApiResponse.success(null);
    }
}
