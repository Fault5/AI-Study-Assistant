package com.example.aistudyassistant.modules.knowledge.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.knowledge.dto.KnowledgePointOptionResponse;
import com.example.aistudyassistant.modules.knowledge.dto.KnowledgePointSaveRequest;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.service.KnowledgePointService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class KnowledgePointController {

    private final KnowledgePointService knowledgePointService;

    public KnowledgePointController(KnowledgePointService knowledgePointService) {
        this.knowledgePointService = knowledgePointService;
    }

    @GetMapping("/knowledge-points")
    public ApiResponse<List<KnowledgePointOptionResponse>> listEnabled(@RequestParam Long subjectId) {
        List<KnowledgePointOptionResponse> list = knowledgePointService.listEnabledBySubjectId(subjectId).stream()
                .map(item -> new KnowledgePointOptionResponse(item.getId(), item.getName()))
                .toList();
        return ApiResponse.success(list);
    }

    @GetMapping("/admin/knowledge-points")
    public ApiResponse<List<KnowledgePoint>> listAdmin(@RequestParam Long subjectId) {
        return ApiResponse.success(knowledgePointService.listAllBySubjectId(subjectId));
    }

    @PostMapping("/admin/knowledge-points")
    public ApiResponse<KnowledgePoint> create(@Valid @RequestBody KnowledgePointSaveRequest request) {
        return ApiResponse.success(knowledgePointService.create(request));
    }

    @PostMapping("/admin/knowledge-points/generate")
    public ApiResponse<List<KnowledgePoint>> generate(@RequestParam Long subjectId) {
        return ApiResponse.success(knowledgePointService.generateWithAi(subjectId));
    }

    @PutMapping("/admin/knowledge-points/{id}")
    public ApiResponse<KnowledgePoint> update(@PathVariable Long id,
                                              @Valid @RequestBody KnowledgePointSaveRequest request) {
        return ApiResponse.success(knowledgePointService.update(id, request));
    }

    @DeleteMapping("/admin/knowledge-points/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        knowledgePointService.delete(id);
        return ApiResponse.success("删除成功", null);
    }
}
