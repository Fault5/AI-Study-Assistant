package com.example.aistudyassistant.modules.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.admin.dto.AdminCreateUserRequest;
import com.example.aistudyassistant.modules.admin.dto.AdminUserResponse;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<IPage<AdminUserResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username) {
        return ApiResponse.success(userService.listPage(page, size, username));
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody AdminCreateUserRequest request) {
        userService.createUser(request.getUsername(), request.getNickname(),
                request.getPassword(), request.getEmail(), request.getRoleCode());
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return ApiResponse.success("状态更新成功", null);
    }

    @PutMapping("/{id}/role")
    public ApiResponse<Void> updateRole(@PathVariable Long id, @RequestParam String roleCode) {
        userService.updateRole(id, roleCode);
        return ApiResponse.success("角色更新成功", null);
    }

    @PutMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @RequestParam String newPassword) {
        userService.resetPassword(id, newPassword);
        return ApiResponse.success("密码重置成功", null);
    }
}
