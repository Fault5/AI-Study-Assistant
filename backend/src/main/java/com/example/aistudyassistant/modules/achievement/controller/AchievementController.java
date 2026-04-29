package com.example.aistudyassistant.modules.achievement.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.achievement.dto.AchievementVO;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public ApiResponse<List<AchievementVO>> getAllAchievements(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(achievementService.getAllAchievements(loginUser.getUserId()));
    }
}
