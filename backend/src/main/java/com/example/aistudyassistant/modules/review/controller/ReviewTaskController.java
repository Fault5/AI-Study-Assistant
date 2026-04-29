package com.example.aistudyassistant.modules.review.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.review.service.ReviewTaskService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/review-tasks")
public class ReviewTaskController {

    private final ReviewTaskService reviewTaskService;

    public ReviewTaskController(ReviewTaskService reviewTaskService) {
        this.reviewTaskService = reviewTaskService;
    }

    @GetMapping("/due")
    public ApiResponse<List<WrongQuestionResponse>> getDueReviewTasks(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(reviewTaskService.getDueReviewTasks(loginUser.getUserId()));
    }
}
