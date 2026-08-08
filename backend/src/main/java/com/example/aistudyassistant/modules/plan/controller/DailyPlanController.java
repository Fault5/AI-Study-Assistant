package com.example.aistudyassistant.modules.plan.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanResponse;
import com.example.aistudyassistant.modules.plan.service.DailyPlanService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日计划 API：首页主入口 GET /api/plan/today。
 */
@RestController
@RequestMapping("/api/plan")
public class DailyPlanController {

    private final DailyPlanService dailyPlanService;

    public DailyPlanController(DailyPlanService dailyPlanService) {
        this.dailyPlanService = dailyPlanService;
    }

    /** 今日计划（无则自动生成）——学生端首页主入口 */
    @GetMapping("/today")
    public ApiResponse<DailyPlanResponse> today(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dailyPlanService.getToday(loginUser.getUserId()));
    }

    /** 手动触发生成某天计划；date 为空则生成今天 */
    @PostMapping("/generate")
    public ApiResponse<DailyPlanResponse> generate(Authentication authentication,
                                                   @RequestParam(required = false) LocalDate date) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dailyPlanService.generate(loginUser.getUserId(), date));
    }

    /** 历史计划（日历视图） */
    @GetMapping("/history")
    public ApiResponse<List<DailyPlanResponse>> history(Authentication authentication,
                                                        @RequestParam(required = false) LocalDate from,
                                                        @RequestParam(required = false) LocalDate to) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dailyPlanService.listHistory(loginUser.getUserId(), from, to));
    }

    /** 标记明细项完成/跳过 */
    @PatchMapping("/items/{itemId}/status")
    public ApiResponse<DailyPlanResponse> updateItemStatus(Authentication authentication,
                                                           @PathVariable Long itemId,
                                                           @RequestParam String status) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dailyPlanService.updateItemStatus(loginUser.getUserId(), itemId, status));
    }
}
