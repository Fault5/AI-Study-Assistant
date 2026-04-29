package com.example.aistudyassistant.modules.points.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.points.dto.PointLogVO;
import com.example.aistudyassistant.modules.points.dto.PointsVO;
import com.example.aistudyassistant.modules.points.service.PointsService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/points")
public class PointsController {

    private final PointsService pointsService;

    public PointsController(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @GetMapping("/info")
    public ApiResponse<PointsVO> getPointsInfo(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(pointsService.getPointsInfo(loginUser.getUserId()));
    }

    @GetMapping("/logs")
    public ApiResponse<List<PointLogVO>> getPointLogs(
            Authentication authentication,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(pointsService.getPointLogs(loginUser.getUserId(), page, size));
    }
}
