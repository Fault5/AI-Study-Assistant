package com.example.aistudyassistant.modules.studyclass.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClassJoinRequest {
    @NotBlank(message = "邀请码不能为空")
    private String inviteCode;
}
