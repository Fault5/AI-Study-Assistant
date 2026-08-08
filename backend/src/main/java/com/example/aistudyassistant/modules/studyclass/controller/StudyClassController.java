package com.example.aistudyassistant.modules.studyclass.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.studyclass.dto.*;
import com.example.aistudyassistant.modules.studyclass.service.StudyClassService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class StudyClassController {

    private final StudyClassService studyClassService;

    public StudyClassController(StudyClassService studyClassService) {
        this.studyClassService = studyClassService;
    }

    @PostMapping
    public ApiResponse<ClassVO> create(Authentication authentication,
                                        @Valid @RequestBody ClassCreateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.create(loginUser.getUserId(), loginUser.getRoleCode(), request));
    }

    @GetMapping
    public ApiResponse<List<ClassVO>> listMyClasses(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.listMyClasses(loginUser.getUserId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ClassVO> getById(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.getById(loginUser.getUserId(), id));
    }

    @PostMapping("/join")
    public ApiResponse<ClassMemberVO> join(Authentication authentication,
                                            @Valid @RequestBody ClassJoinRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.join(loginUser.getUserId(), request.getInviteCode()));
    }

    @GetMapping("/{id}/members")
    public ApiResponse<List<ClassMemberVO>> getMembers(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.getMembers(loginUser.getUserId(), id));
    }

    @GetMapping("/{id}/report")
    public ApiResponse<ClassReportVO> getReport(Authentication authentication,
                                                  @PathVariable Long id,
                                                  @RequestParam(required = false) String reportType) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.getReport(loginUser.getUserId(), id, reportType));
    }

    @DeleteMapping("/{id}/leave")
    public ApiResponse<Void> leave(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        studyClassService.leave(loginUser.getUserId(), id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        studyClassService.delete(loginUser.getUserId(), id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ApiResponse<Void> kickMember(Authentication authentication,
                                        @PathVariable Long id,
                                        @PathVariable Long userId) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        studyClassService.kickMember(loginUser.getUserId(), id, userId);
        return ApiResponse.success("移除成功", null);
    }

    @PostMapping("/{id}/assign-exercise")
    public ApiResponse<Void> assignExercise(Authentication authentication,
                                             @PathVariable Long id,
                                             @RequestBody java.util.Map<String, Object> body) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        studyClassService.assignExercise(loginUser.getUserId(), id, body);
        return ApiResponse.success("布置成功", null);
    }

    @GetMapping("/{id}/stats")
    public ApiResponse<java.util.Map<String, Object>> getStats(Authentication authentication,
                                                                @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyClassService.getClassStats(loginUser.getUserId(), id));
    }
}
