package com.example.aistudyassistant.modules.review.service;

import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;

import java.util.List;

public interface ReviewTaskService {
    List<WrongQuestionResponse> getDueReviewTasks(Long userId);

    void generateReviewTasks(Long userId);

    void sendReviewReminders();
}
