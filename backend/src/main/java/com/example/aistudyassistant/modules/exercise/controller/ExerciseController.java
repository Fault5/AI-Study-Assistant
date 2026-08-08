package com.example.aistudyassistant.modules.exercise.controller;

import com.alibaba.excel.EasyExcel;
import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecommendResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExercisePaperResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecordExportRow;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecordResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseSubmitRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseSubmitResponse;
import com.example.aistudyassistant.modules.exercise.service.ExerciseService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
    }

    @GetMapping
    public ApiResponse<List<ExerciseRecordResponse>> list(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(exerciseService.listMine(loginUser.getUserId()));
    }

    @GetMapping("/papers")
    public ApiResponse<PageResult<ExercisePaperResponse>> listPapers(
            Authentication authentication,
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(exerciseService.listPapers(loginUser.getUserId(), page, size, subjectId, startDate, endDate));
    }

    @PostMapping("/generate")
    public ApiResponse<ExerciseGenerateResponse> generate(Authentication authentication,
                                                          @Valid @RequestBody ExerciseGenerateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(exerciseService.generate(loginUser.getUserId(), request));
    }

    @GetMapping("/recommend")
    public ApiResponse<ExerciseRecommendResponse> recommend(Authentication authentication,
                                                            @RequestParam Long subjectId) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(exerciseService.recommend(loginUser.getUserId(), subjectId));
    }

    @PostMapping("/submit")
    public ApiResponse<ExerciseSubmitResponse> submit(Authentication authentication,
                                                      @Valid @RequestBody ExerciseSubmitRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(exerciseService.submit(loginUser, request));
    }

    @GetMapping("/export")
    public void export(Authentication authentication, HttpServletResponse response) throws Exception {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + java.net.URLEncoder.encode("练习记录", "UTF-8") + ".xlsx");
        List<ExerciseRecordExportRow> data = exerciseService.getExportData(loginUser.getUserId());
        EasyExcel.write(response.getOutputStream(), ExerciseRecordExportRow.class).sheet("练习记录").doWrite(data);
    }
}
