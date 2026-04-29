package com.example.aistudyassistant.modules.user.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.user.dto.ChangePasswordRequest;
import com.example.aistudyassistant.modules.user.dto.UpdateProfileRequest;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<LoginUser> currentUser(Authentication authentication) {
        return ApiResponse.success((LoginUser) authentication.getPrincipal());
    }

    @PutMapping("/profile")
    public ApiResponse<LoginUser> updateProfile(@Valid @RequestBody UpdateProfileRequest request,
                                                Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        userService.updateProfile(loginUser.getUserId(), request.getNickname(), request.getEmail(), request.getPhone());
        return ApiResponse.success("更新成功", userService.getLoginUser(loginUser.getUserId()));
    }

    @PostMapping("/avatar")
    public ApiResponse<LoginUser> uploadAvatar(@RequestParam("file") MultipartFile file,
                                               Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        userService.uploadAvatar(loginUser.getUserId(), file);
        return ApiResponse.success(userService.getLoginUser(loginUser.getUserId()));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                            Authentication authentication) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        userService.changePassword(loginUser.getUserId(), request.getOldPassword(), request.getNewPassword());
        return ApiResponse.success("密码修改成功", null);
    }
}
