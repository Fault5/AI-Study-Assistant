package com.example.aistudyassistant.modules.message.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.message.dto.SendMessageRequest;
import com.example.aistudyassistant.modules.message.service.MessageService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final MessageService messageService;

    public NotificationController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 发送通知给指定用户
     */
    @PostMapping("/send")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ApiResponse<Void> send(@RequestBody SendMessageRequest request, Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String type = request.getType() != null ? request.getType() : "SYSTEM";

        if (request.getUserIds() != null && !request.getUserIds().isEmpty()) {
            messageService.sendToUsers(request.getUserIds(), type, request.getTitle(), request.getContent());
        } else if (request.getTargetRole() != null && !request.getTargetRole().isEmpty()) {
            messageService.sendToRole(request.getTargetRole(), type, request.getTitle(), request.getContent());
        } else {
            messageService.sendBroadcast(type, request.getTitle(), request.getContent());
        }

        return ApiResponse.success(null);
    }

    /**
     * 发送通知给所有学生
     */
    @PostMapping("/send-to-students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ApiResponse<Void> sendToStudents(@RequestBody SendMessageRequest request) {
        messageService.sendToRole("USER", request.getType(), request.getTitle(), request.getContent());
        return ApiResponse.success(null);
    }

    /**
     * 发送通知给所有用户（广播）
     */
    @PostMapping("/broadcast")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> broadcast(@RequestBody SendMessageRequest request) {
        messageService.sendBroadcast(request.getType(), request.getTitle(), request.getContent());
        return ApiResponse.success(null);
    }
}
