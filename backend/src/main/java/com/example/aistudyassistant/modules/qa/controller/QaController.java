package com.example.aistudyassistant.modules.qa.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.qa.dto.session.QaMessageResponse;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionCreateRequest;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionMessageRequest;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionMessageResult;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionResponse;
import com.example.aistudyassistant.modules.qa.service.QaService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/qa")
public class QaController {

    private final QaService qaService;

    public QaController(QaService qaService) {
        this.qaService = qaService;
    }

    @PostMapping("/sessions")
    public ApiResponse<QaSessionResponse> createSession(Authentication authentication,
                                                        @RequestBody(required = false) QaSessionCreateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(qaService.createSession(loginUser, request));
    }

    @GetMapping("/sessions")
    public ApiResponse<List<QaSessionResponse>> listSessions(Authentication authentication,
                                                             @RequestParam(required = false) String keyword) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(qaService.listSessions(loginUser.getUserId(), keyword));
    }

    @GetMapping("/sessions/{id}/messages")
    public ApiResponse<List<QaMessageResponse>> listMessages(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(qaService.listMessages(loginUser.getUserId(), id));
    }

    @GetMapping("/sessions/{id}/messages/search")
    public ApiResponse<List<QaMessageResponse>> searchMessages(Authentication authentication,
                                                               @PathVariable Long id,
                                                               @RequestParam String keyword) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(qaService.searchMessages(loginUser.getUserId(), id, keyword));
    }

    @GetMapping("/sessions/{id}/export")
    public void exportSession(Authentication authentication,
                              @PathVariable Long id,
                              @RequestParam(defaultValue = "md") String format,
                              HttpServletResponse response) throws Exception {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String normalizedFormat = "txt".equalsIgnoreCase(format) ? "txt" : "md";
        String content = qaService.exportSession(loginUser.getUserId(), id, normalizedFormat);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + java.net.URLEncoder.encode("qa-session-" + id, StandardCharsets.UTF_8) + "." + normalizedFormat);
        response.getWriter().write(content);
    }

    @PostMapping("/sessions/{id}/messages")
    public ApiResponse<QaSessionMessageResult> sendMessage(Authentication authentication,
                                                           @PathVariable Long id,
                                                           @Valid @RequestBody QaSessionMessageRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(qaService.sendMessage(loginUser, id, request));
    }

    @PostMapping("/sessions/{id}/messages/stream")
    public SseEmitter sendMessageStream(Authentication authentication,
                                        @PathVariable Long id,
                                        @Valid @RequestBody QaSessionMessageRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return qaService.sendMessageStream(loginUser, id, request);
    }

    @PutMapping("/sessions/{sessionId}")
    public ApiResponse<Void> renameSession(Authentication authentication,
                                            @PathVariable Long sessionId,
                                            @RequestBody java.util.Map<String, String> body) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String title = body.get("title");
        qaService.renameSession(loginUser.getUserId(), sessionId, title);
        return ApiResponse.success("重命名成功", null);
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> deleteSession(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        qaService.deleteSession(loginUser.getUserId(), id);
        return ApiResponse.success("删除成功", null);
    }

    @DeleteMapping("/sessions")
    public ApiResponse<Void> deleteSessions(Authentication authentication,
                                             @RequestBody java.util.List<Long> ids) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        for (Long id : ids) {
            qaService.deleteSession(loginUser.getUserId(), id);
        }
        return ApiResponse.success("删除成功", null);
    }
}
