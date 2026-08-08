package com.example.aistudyassistant.modules.document.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.document.dto.DocumentResponse;
import com.example.aistudyassistant.modules.document.service.DocumentService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/student/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/upload")
    public ApiResponse<DocumentResponse> upload(
            Authentication authentication,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long subjectId) throws IOException {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(documentService.upload(loginUser.getUserId(), subjectId, file));
    }

    @GetMapping
    public ApiResponse<List<DocumentResponse>> list(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(documentService.listMine(loginUser.getUserId()));
    }

    @PostMapping("/{id}/summarize")
    public ApiResponse<DocumentResponse> summarize(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(documentService.summarize(loginUser.getUserId(), id));
    }

    @PostMapping("/{id}/ask")
    public ApiResponse<String> askAboutDocument(Authentication authentication,
                                                @PathVariable Long id,
                                                @RequestBody java.util.Map<String, String> body) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String question = body.get("question");
        return ApiResponse.success(documentService.askAboutDocument(loginUser.getUserId(), id, question));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        documentService.delete(loginUser.getUserId(), id);
        return ApiResponse.success("删除成功", null);
    }
}
