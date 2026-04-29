package com.example.aistudyassistant.modules.admin.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.studyclass.dto.ClassVO;
import com.example.aistudyassistant.modules.studyclass.service.StudyClassService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/classes")
public class AdminClassController {

    private final StudyClassService studyClassService;

    public AdminClassController(StudyClassService studyClassService) {
        this.studyClassService = studyClassService;
    }

    @GetMapping
    public ApiResponse<List<ClassVO>> listAll() {
        return ApiResponse.success(studyClassService.listAllClasses());
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        studyClassService.adminDelete(id);
        return ApiResponse.success(null);
    }
}
