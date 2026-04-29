package com.example.aistudyassistant.modules.subject.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.subject.dto.SubjectSaveRequest;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping("/subjects/enabled")
    public ApiResponse<List<SubjectOptionResponse>> enabled() {
        List<SubjectOptionResponse> list = subjectService.listEnabled().stream()
                .map(item -> new SubjectOptionResponse(item.getId(), item.getName()))
                .collect(Collectors.toList());
        return ApiResponse.success(list);
    }

    @GetMapping("/admin/subjects")
    public ApiResponse<List<Subject>> listAdmin() {
        return ApiResponse.success(subjectService.listAll());
    }

    @PostMapping("/admin/subjects")
    public ApiResponse<Subject> create(@Valid @RequestBody SubjectSaveRequest request) {
        return ApiResponse.success(subjectService.create(request));
    }

    @PutMapping("/admin/subjects/{id}")
    public ApiResponse<Subject> update(@PathVariable Long id, @Valid @RequestBody SubjectSaveRequest request) {
        return ApiResponse.success(subjectService.update(id, request));
    }

    @DeleteMapping("/admin/subjects/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        subjectService.delete(id);
        return ApiResponse.success("删除成功", null);
    }

    public record SubjectOptionResponse(Long id, String name) {
    }
}
