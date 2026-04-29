package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QaStreamErrorResponse {

    private Integer code;
    private String message;
}
