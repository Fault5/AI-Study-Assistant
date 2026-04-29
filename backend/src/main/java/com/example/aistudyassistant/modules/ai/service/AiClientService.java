package com.example.aistudyassistant.modules.ai.service;

import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;

import java.util.List;
import java.util.function.Consumer;

public interface AiClientService {

    String chat(String question);

    String chatWithContext(String systemPrompt, List<AiChatMessage> messages);

    void streamChatWithContext(String systemPrompt, List<AiChatMessage> messages, Consumer<String> chunkConsumer);

    String inferSubjectName(String content);

    String inferKnowledgePoint(String subjectName, String content);

    String buildExercisePaper(String subjectName, String topic, String questionType, String difficulty, Integer count);

    String evaluateEssayAnswer(String subjectName,
                               String topic,
                               String difficulty,
                               String stem,
                               String referenceAnswer,
                               String studentAnswer);

    String analyzeWrongQuestion(String stem, String userAnswer, String correctAnswer);

    String summarize(String content);
}
