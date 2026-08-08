package com.example.aistudyassistant.modules.wrongquestion.controller;

import com.alibaba.excel.EasyExcel;
import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.wrongquestion.dto.WeakPointAnalysisResponse;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionExportRow;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionMasteredRequest;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionRedoRequest;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionRedoResponse;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;
import com.example.aistudyassistant.modules.wrongquestion.service.WrongQuestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wrong-questions")
public class WrongQuestionController {

    private final WrongQuestionService wrongQuestionService;
    private final ObjectMapper objectMapper;

    public WrongQuestionController(WrongQuestionService wrongQuestionService,
                                   ObjectMapper objectMapper) {
        this.wrongQuestionService = wrongQuestionService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public ApiResponse<PageResult<WrongQuestionResponse>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String questionType,
            @RequestParam(required = false) Integer mastered) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.listMine(
                loginUser.getUserId(), page, size, subjectId, questionType, mastered));
    }

    @GetMapping("/{id}")
    public ApiResponse<WrongQuestionResponse> detail(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.getMine(loginUser.getUserId(), id));
    }

    @PutMapping("/{id}/mastered")
    public ApiResponse<WrongQuestionResponse> updateMastered(Authentication authentication,
                                                            @PathVariable Long id,
                                                            @Valid @RequestBody WrongQuestionMasteredRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.updateMastered(loginUser.getUserId(), id, request.getMastered()));
    }

    @PostMapping("/redo")
    public ApiResponse<WrongQuestionRedoResponse> redo(Authentication authentication,
                                                       @RequestBody WrongQuestionRedoRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.redo(loginUser.getUserId(), request));
    }

    @GetMapping("/due-today")
    public ApiResponse<List<WrongQuestionResponse>> dueToday(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.getDueToday(loginUser.getUserId()));
    }

    @GetMapping("/weak-analysis")
    public ApiResponse<WeakPointAnalysisResponse> weakAnalysis(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.analyzeWeakPoints(loginUser.getUserId()));
    }

    @PostMapping("/flashcards")
    public ApiResponse<List<Map<String, String>>> generateFlashcards(Authentication authentication,
                                                                       @RequestParam(required = false) Long subjectId) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(wrongQuestionService.generateFlashcards(loginUser.getUserId(), subjectId));
    }

    @GetMapping("/export")
    public void export(Authentication authentication,
                       HttpServletResponse response,
                       @RequestParam(required = false) Long subjectId,
                       @RequestParam(required = false) String questionType,
                       @RequestParam(required = false) Integer mastered,
                       @RequestParam(defaultValue = "false") boolean dueToday,
                       @RequestParam(defaultValue = "excel") String format) throws Exception {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String normalizedFormat = format == null ? "excel" : format.toLowerCase();

        if ("json".equals(normalizedFormat)) {
            response.setContentType("application/json;charset=UTF-8");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + java.net.URLEncoder.encode("错题本", StandardCharsets.UTF_8) + ".json");
            List<WrongQuestionResponse> data = wrongQuestionService.listForExport(loginUser.getUserId(), subjectId, questionType, mastered, dueToday);
            response.getWriter().write(objectMapper.writeValueAsString(data));
            return;
        }

        if ("md".equals(normalizedFormat) || "txt".equals(normalizedFormat)) {
            List<WrongQuestionResponse> data = wrongQuestionService.listForExport(loginUser.getUserId(), subjectId, questionType, mastered, dueToday);
            StringBuilder builder = new StringBuilder();
            if ("md".equals(normalizedFormat)) {
                builder.append("# 错题导出\n\n");
                for (WrongQuestionResponse item : data) {
                    builder.append("## ").append(item.getQuestionStem()).append("\n\n")
                            .append("- 学科：").append(item.getSubjectName()).append("\n")
                            .append("- 题型：").append(item.getQuestionType()).append("\n")
                            .append("- 我的答案：").append(item.getUserAnswer()).append("\n")
                            .append("- 正确答案：").append(item.getCorrectAnswer()).append("\n")
                            .append("- 解析：").append(item.getAnalysis()).append("\n\n");
                }
            } else {
                builder.append("错题导出\n\n");
                for (WrongQuestionResponse item : data) {
                    builder.append("题干：").append(item.getQuestionStem()).append("\n")
                            .append("学科：").append(item.getSubjectName()).append("  题型：").append(item.getQuestionType()).append("\n")
                            .append("我的答案：").append(item.getUserAnswer()).append("\n")
                            .append("正确答案：").append(item.getCorrectAnswer()).append("\n")
                            .append("解析：").append(item.getAnalysis()).append("\n\n");
                }
            }
            response.setContentType("text/plain;charset=UTF-8");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + java.net.URLEncoder.encode("错题本", StandardCharsets.UTF_8) + "." + normalizedFormat);
            response.getWriter().write(builder.toString());
            return;
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + java.net.URLEncoder.encode("错题本", "UTF-8") + ".xlsx");
        List<WrongQuestionExportRow> data = wrongQuestionService.getExportData(loginUser.getUserId(), subjectId, questionType, mastered, dueToday);
        EasyExcel.write(response.getOutputStream(), WrongQuestionExportRow.class).sheet("错题本").doWrite(data);
    }
}
