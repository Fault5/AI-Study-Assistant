package com.example.aistudyassistant.modules.wrongquestion.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WrongQuestionMasteredRequest {

    @NotNull(message = "掌握状态不能为空")
    private Integer mastered;
}
