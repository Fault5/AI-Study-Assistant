package com.example.aistudyassistant.modules.studyrecord.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionEndRequest;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionResponse;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionStartRequest;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/studyrecord")
public class StudyRecordController {

    private final StudyRecordService studyRecordService;

    public StudyRecordController(StudyRecordService studyRecordService) {
        this.studyRecordService = studyRecordService;
    }

    @GetMapping("/list")
    public ApiResponse<Page<StudyRecord>> list(Authentication authentication,
                                                @RequestParam(required = false) String bizType,
                                                @RequestParam(defaultValue = "1") long current,
                                                @RequestParam(defaultValue = "20") long size) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyRecordService.listRecords(loginUser.getUserId(), bizType, current, size));
    }

    @PostMapping("/check-in")
    public ApiResponse<StudyRecordService.CheckInResult> checkIn(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyRecordService.checkIn(loginUser.getUserId()));
    }

    @PostMapping("/session/start")
    public ApiResponse<StudySessionResponse> startSession(Authentication authentication,
                                                          @Valid @RequestBody StudySessionStartRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyRecordService.startSession(loginUser.getUserId(), request));
    }

    @PostMapping("/session/end")
    public ApiResponse<StudySessionResponse> endSession(Authentication authentication,
                                                        @Valid @RequestBody StudySessionEndRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(studyRecordService.endSession(loginUser.getUserId(), request));
    }
}
