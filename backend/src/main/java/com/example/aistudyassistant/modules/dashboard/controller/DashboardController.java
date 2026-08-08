package com.example.aistudyassistant.modules.dashboard.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.dashboard.dto.AdminDashboardResponse;
import com.example.aistudyassistant.modules.dashboard.dto.StudentDashboardResponse;
import com.example.aistudyassistant.modules.dashboard.dto.TeacherDashboardResponse;
import com.example.aistudyassistant.modules.dashboard.service.DashboardService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard/student")
    public ApiResponse<StudentDashboardResponse> studentDashboard(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dashboardService.getStudentDashboard(loginUser.getUserId()));
    }

    @GetMapping("/admin/dashboard")
    public ApiResponse<AdminDashboardResponse> adminDashboard() {
        return ApiResponse.success(dashboardService.getAdminDashboard());
    }

    @GetMapping("/teacher/dashboard")
    @PreAuthorize("hasRole('TEACHER')")
    public ApiResponse<TeacherDashboardResponse> teacherDashboard(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dashboardService.getTeacherDashboard(loginUser.getUserId()));
    }

    @PostMapping("/dashboard/student/study-plan")
    public ApiResponse<String> generateStudyPlan(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(dashboardService.generateStudyPlan(loginUser.getUserId()));
    }
}
