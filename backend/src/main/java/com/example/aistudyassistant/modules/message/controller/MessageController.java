package com.example.aistudyassistant.modules.message.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.modules.message.dto.MessageVO;
import com.example.aistudyassistant.modules.message.dto.UnreadCountVO;
import com.example.aistudyassistant.modules.message.service.MessageService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public ApiResponse<PageResult<MessageVO>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String type) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(messageService.list(loginUser.getUserId(), type, page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountVO> unreadCount(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(messageService.getUnreadCount(loginUser.getUserId()));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> markRead(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        messageService.markRead(loginUser.getUserId(), id);
        return ApiResponse.success(null);
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> markAllRead(Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        messageService.markAllRead(loginUser.getUserId());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        messageService.delete(loginUser.getUserId(), id);
        return ApiResponse.success(null);
    }
}
