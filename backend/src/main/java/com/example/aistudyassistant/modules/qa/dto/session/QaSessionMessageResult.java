package com.example.aistudyassistant.modules.qa.dto.session;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QaSessionMessageResult {

    private QaSessionResponse session;
    private QaMessageResponse userMessage;
    private QaMessageResponse assistantMessage;
    private List<QaMessageResponse> messages;
}
