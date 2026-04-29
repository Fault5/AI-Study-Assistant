package com.example.aistudyassistant.modules.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(max = 50, message = "昵称不能超过50个字符")
    private String nickname;

    @Size(max = 100, message = "邮箱不能超过100个字符")
    private String email;

    @Size(max = 20, message = "手机号不能超过20个字符")
    private String phone;
}
