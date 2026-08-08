package com.example.aistudyassistant.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度需为4-20位")
    private String username;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称长度不能超过20位")
    private String nickname;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 100, message = "密码长度需为8-100位")
    private String password;

    private String email;
    private String emailOtp;
    private String captchaId;
    private String captchaCode;
}
