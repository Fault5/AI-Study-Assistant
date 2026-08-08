package com.example.aistudyassistant.modules.summary.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.summary.dto.SummaryGenerateRequest;
import com.example.aistudyassistant.modules.summary.dto.SummaryResponse;
import com.example.aistudyassistant.modules.summary.service.SummaryService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/summary")
public class SummaryController {

    private final SummaryService summaryService;

    public SummaryController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @PostMapping("/generate")
    public ApiResponse<SummaryResponse> generate(Authentication authentication,
                                                 @Valid @RequestBody SummaryGenerateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(summaryService.generate(loginUser.getUserId(), request.getPeriodType()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        summaryService.delete(loginUser.getUserId(), id);
        return ApiResponse.success("删除成功", null);
    }

    @GetMapping("/list")
    public ApiResponse<List<SummaryResponse>> list(Authentication authentication,
                                                   @RequestParam(required = false) String periodType) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(summaryService.list(loginUser.getUserId(), periodType));
    }
}
