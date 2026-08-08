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

    /**
     * 让 AI 生成某学科最常见的一批知识点名称（JSON 数组），供自动补齐知识库使用。
     */
    String generateKnowledgePoints(String subjectName);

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
