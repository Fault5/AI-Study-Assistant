package com.example.aistudyassistant.modules.studyrecord.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionEndRequest;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionResponse;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionStartRequest;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/studyrecord")
public class StudyRecordController {

    private final StudyRecordService studyRecordService;

    public StudyRecordController(StudyRecordService studyRecordService) {
        this.studyRecordService = studyRecordService;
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
