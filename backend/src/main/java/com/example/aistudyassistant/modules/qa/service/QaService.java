package com.example.aistudyassistant.modules.qa.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.dto.AiChatMessage;
import com.example.aistudyassistant.modules.ai.entity.AiModelConfig;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiConfigService;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.service.KnowledgePointService;
import com.example.aistudyassistant.modules.qa.dto.QaAskRequest;
import com.example.aistudyassistant.modules.qa.dto.session.ExerciseReviewContext;
import com.example.aistudyassistant.modules.qa.dto.session.ExerciseReviewQuestionItem;
import com.example.aistudyassistant.modules.qa.dto.session.QaMessageResponse;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionCreateRequest;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionMessageRequest;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionMessageResult;
import com.example.aistudyassistant.modules.qa.dto.session.QaSessionResponse;
import com.example.aistudyassistant.modules.qa.dto.session.QaStreamErrorResponse;
import com.example.aistudyassistant.modules.qa.entity.QaMessage;
import com.example.aistudyassistant.modules.qa.entity.QaRecord;
import com.example.aistudyassistant.modules.qa.entity.QaSession;
import com.example.aistudyassistant.modules.qa.mapper.QaMessageMapper;
import com.example.aistudyassistant.modules.qa.mapper.QaRecordMapper;
import com.example.aistudyassistant.modules.qa.mapper.QaSessionMapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Service
public class QaService {

    private static final Logger log = LoggerFactory.getLogger(QaService.class);
    private static final String SUBJECT_SOURCE_MANUAL = "MANUAL";
    private static final String SUBJECT_SOURCE_INFERRED = "INFERRED";
    private static final String SUBJECT_SOURCE_UNKNOWN = "UNKNOWN";
    private static final int CONTEXT_MESSAGE_LIMIT = 12;
    private static final int EXERCISE_REVIEW_DETAIL_LIMIT = 8;
    private static final int STEM_MAX_LENGTH = 120;
    private static final int ANALYSIS_MAX_LENGTH = 100;
    private static final int COMMENT_MAX_LENGTH = 80;

    private final QaRecordMapper qaRecordMapper;
    private final QaSessionMapper qaSessionMapper;
    private final QaMessageMapper qaMessageMapper;
    private final AiClientService aiClientService;
    private final AiConfigService aiConfigService;
    private final SubjectService subjectService;
    private final KnowledgePointService knowledgePointService;
    private final StudyRecordService studyRecordService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final Executor qaStreamExecutor;

    public QaService(QaRecordMapper qaRecordMapper,
                     QaSessionMapper qaSessionMapper,
                     QaMessageMapper qaMessageMapper,
                     AiClientService aiClientService,
                     AiConfigService aiConfigService,
                     SubjectService subjectService,
                     KnowledgePointService knowledgePointService,
                     StudyRecordService studyRecordService,
                     ObjectMapper objectMapper,
                     TransactionTemplate transactionTemplate,
                     @Qualifier("qaStreamExecutor") Executor qaStreamExecutor) {
        this.qaRecordMapper = qaRecordMapper;
        this.qaSessionMapper = qaSessionMapper;
        this.qaMessageMapper = qaMessageMapper;
        this.aiClientService = aiClientService;
        this.aiConfigService = aiConfigService;
        this.subjectService = subjectService;
        this.knowledgePointService = knowledgePointService;
        this.studyRecordService = studyRecordService;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
        this.qaStreamExecutor = qaStreamExecutor;
    }

    /**
     * @deprecated Legacy endpoint – replaced by session-based API. No longer called from the controller.
     */
    @Deprecated
    public QaRecord ask(LoginUser loginUser, QaAskRequest request) {
        QaRecord record = new QaRecord();
        record.setUserId(loginUser.getUserId());
        record.setSubjectId(request.getSubjectId());
        record.setQuestion(request.getQuestion());
        record.setAnswer(aiClientService.chat(request.getQuestion()));
        record.setModelName(aiConfigService.getEnabledConfig().getModelName());
        qaRecordMapper.insert(record);
        return record;
    }

    /**
     * @deprecated Legacy endpoint – replaced by session-based API. No longer called from the controller.
     */
    @Deprecated
    public List<QaRecord> listMine(Long userId) {
        return qaRecordMapper.selectList(new LambdaQueryWrapper<QaRecord>()
                .eq(QaRecord::getUserId, userId)
                .orderByDesc(QaRecord::getCreateTime));
    }

    @Transactional
    public void deleteSession(Long userId, Long sessionId) {
        QaSession session = getOwnedSession(userId, sessionId);
        qaMessageMapper.delete(new LambdaQueryWrapper<QaMessage>().eq(QaMessage::getSessionId, sessionId));
        qaSessionMapper.deleteById(sessionId);
    }

    public void renameSession(Long userId, Long sessionId, String title) {
        QaSession session = getOwnedSession(userId, sessionId);
        if (!StringUtils.hasText(title)) {
            throw new BusinessException(400, "标题不能为空");
        }
        session.setTitle(title.trim());
        qaSessionMapper.updateById(session);
    }

    @Transactional
    public QaSessionResponse createSession(LoginUser loginUser, QaSessionCreateRequest request) {
        SubjectDecision subjectDecision = resolveSubjectDecision(request == null ? null : request.getSubjectId(), null);
        QaSession session = new QaSession();
        session.setUserId(loginUser.getUserId());
        session.setSubjectId(subjectDecision.subjectId());
        session.setSubjectSource(subjectDecision.subjectSource());
        session.setTitle("新对话");
        session.setLastMessageAt(LocalDateTime.now());
        qaSessionMapper.insert(session);
        return toSessionResponse(session, subjectDecision.subjectName());
    }

    public List<QaSessionResponse> listSessions(Long userId, String keyword) {
        LambdaQueryWrapper<QaSession> wrapper = new LambdaQueryWrapper<QaSession>()
                .eq(QaSession::getUserId, userId);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(QaSession::getTitle, keyword);
        }
        List<QaSession> sessions = qaSessionMapper.selectList(wrapper
                .orderByDesc(QaSession::getLastMessageAt)
                .orderByDesc(QaSession::getId));
        Map<Long, Subject> subjectMap = buildSubjectMap();
        return sessions.stream()
                .map(item -> toSessionResponse(item, getSubjectName(subjectMap, item.getSubjectId())))
                .collect(Collectors.toList());
    }

    public List<QaMessageResponse> listMessages(Long userId, Long sessionId) {
        QaSession session = getOwnedSession(userId, sessionId);
        Map<Long, Subject> subjectMap = buildSubjectMap();
        List<QaMessage> messages = qaMessageMapper.selectList(new LambdaQueryWrapper<QaMessage>()
                .eq(QaMessage::getSessionId, session.getId())
                .orderByAsc(QaMessage::getCreateTime)
                .orderByAsc(QaMessage::getId));
        return messages.stream()
                .map(item -> toMessageResponse(item, getSubjectName(subjectMap, item.getSubjectId())))
                .collect(Collectors.toList());
    }

    public List<QaMessageResponse> searchMessages(Long userId, Long sessionId, String keyword) {
        QaSession session = getOwnedSession(userId, sessionId);
        if (!StringUtils.hasText(keyword)) {
            return listMessages(userId, sessionId);
        }
        Map<Long, Subject> subjectMap = buildSubjectMap();
        List<QaMessage> messages = qaMessageMapper.selectList(new LambdaQueryWrapper<QaMessage>()
                .eq(QaMessage::getSessionId, session.getId())
                .like(QaMessage::getContent, keyword.trim())
                .orderByAsc(QaMessage::getCreateTime)
                .orderByAsc(QaMessage::getId));
        return messages.stream()
                .map(item -> toMessageResponse(item, getSubjectName(subjectMap, item.getSubjectId())))
                .collect(Collectors.toList());
    }

    public String exportSession(Long userId, Long sessionId, String format) {
        QaSession session = getOwnedSession(userId, sessionId);
        List<QaMessageResponse> messages = listMessages(userId, sessionId);
        String title = StringUtils.hasText(session.getTitle()) ? session.getTitle() : ("会话-" + sessionId);

        StringBuilder builder = new StringBuilder();
        if ("txt".equalsIgnoreCase(format)) {
            builder.append(title).append("\n\n");
            for (QaMessageResponse msg : messages) {
                String role = "user".equalsIgnoreCase(msg.getRole()) ? "我" : "AI助手";
                builder.append("[").append(role).append("] ")
                        .append(msg.getContent() == null ? "" : msg.getContent())
                        .append("\n\n");
            }
            return builder.toString();
        }

        builder.append("# ").append(title).append("\n\n");
        for (QaMessageResponse msg : messages) {
            String role = "user".equalsIgnoreCase(msg.getRole()) ? "我" : "AI助手";
            builder.append("## ").append(role).append("\n\n")
                    .append(msg.getContent() == null ? "" : msg.getContent())
                    .append("\n\n");
        }
        return builder.toString();
    }

    public QaSessionMessageResult sendMessage(LoginUser loginUser, Long sessionId, QaSessionMessageRequest request) {
        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(400, "消息内容不能为空");
        }
        QaSession session = getOwnedSession(loginUser.getUserId(), sessionId);
        SubjectDecision subjectDecision = resolveSubjectDecision(request.getSubjectId(), request.getContent());
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String content = request.getContent().trim();
        String topic = resolveTopic(subjectDecision, content);
        ExerciseReviewContext exerciseReviewContext = normalizeExerciseReviewContext(request.getExerciseReviewContext(), subjectDecision);

        QaMessage userMessage = saveUserMessage(loginUser.getUserId(), session.getId(), content, subjectDecision);
        List<QaMessage> historyMessages = loadContextMessages(session.getId());
        List<AiChatMessage> aiMessages = buildAiMessages(historyMessages, exerciseReviewContext);
        String answer = aiClientService.chatWithContext(buildQaSystemPrompt(subjectDecision, exerciseReviewContext), aiMessages);

        QaMessage assistantMessage = saveAssistantMessageAndSession(
                loginUser.getUserId(),
                session,
                content,
                subjectDecision,
                topic,
                config.getModelName(),
                answer,
                LocalDateTime.now());

        return buildSessionMessageResult(session, subjectDecision, userMessage, assistantMessage, true);
    }

    public SseEmitter sendMessageStream(LoginUser loginUser, Long sessionId, QaSessionMessageRequest request) {
        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(400, "消息内容不能为空");
        }
        SseEmitter emitter = new SseEmitter(300000L);
        CompletableFuture.runAsync(() -> {
            try {
                executeStreamMessage(loginUser, sessionId, request, emitter);
            } catch (Exception exception) {
                handleStreamError(emitter, exception);
            }
        }, qaStreamExecutor);
        return emitter;
    }

    public void executeStreamMessage(LoginUser loginUser, Long sessionId, QaSessionMessageRequest request, SseEmitter emitter) throws IOException {
        QaSession session = getOwnedSession(loginUser.getUserId(), sessionId);
        // 优先用请求指定的 subjectId，其次复用 session 已有的，避免每条消息都重新推断学科
        Long effectiveSubjectId = request.getSubjectId() != null ? request.getSubjectId() : session.getSubjectId();
        SubjectDecision subjectDecision = resolveSubjectDecision(effectiveSubjectId, request.getContent());
        AiModelConfig config = aiConfigService.getEnabledConfig();
        String content = request.getContent().trim();
        ExerciseReviewContext exerciseReviewContext = normalizeExerciseReviewContext(request.getExerciseReviewContext(), subjectDecision);

        QaMessage userMessage = saveUserMessage(loginUser.getUserId(), session.getId(), content, subjectDecision);
        List<QaMessage> historyMessages = loadContextMessages(session.getId());
        List<AiChatMessage> aiMessages = buildAiMessages(historyMessages, exerciseReviewContext);

        StringBuilder answerBuilder = new StringBuilder();
        aiClientService.streamChatWithContext(buildQaSystemPrompt(subjectDecision, exerciseReviewContext), aiMessages, chunk -> {
            answerBuilder.append(chunk);
            try {
                emitter.send(SseEmitter.event().name("delta").data(chunk));
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        });

        // resolveTopic 涉及 AI 推断，移到 streaming 结束后执行，不阻塞首 token 到达
        String topic = resolveTopic(subjectDecision, content);

        QaMessage assistantMessage = saveAssistantMessageAndSession(
                loginUser.getUserId(),
                session,
                content,
                subjectDecision,
                topic,
                config.getModelName(),
                answerBuilder.toString(),
                LocalDateTime.now());

        QaSessionMessageResult result = buildSessionMessageResult(session, subjectDecision, userMessage, assistantMessage, false);
        emitter.send(SseEmitter.event().name("complete").data(result));
        emitter.complete();
    }

    private void handleStreamError(SseEmitter emitter, Exception exception) {
        log.error("流式问答失败", exception);
        try {
            Integer code = 500;
            String message = "流式问答失败，请稍后重试";
            if (exception instanceof BusinessException businessException) {
                code = businessException.getCode();
                message = businessException.getMessage();
            }
            QaStreamErrorResponse errorResponse = new QaStreamErrorResponse(code, message);
            emitter.send(SseEmitter.event().name("error").data(errorResponse));
            emitter.completeWithError(exception);
        } catch (IOException ioException) {
            emitter.completeWithError(ioException);
        }
    }

    private QaSession getOwnedSession(Long userId, Long sessionId) {
        QaSession session = qaSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (!userId.equals(session.getUserId())) {
            throw new BusinessException(403, "无权访问该会话");
        }
        return session;
    }

    private QaMessage saveUserMessage(Long userId, Long sessionId, String content, SubjectDecision subjectDecision) {
        return transactionTemplate.execute(status -> {
            QaMessage userMessage = new QaMessage();
            userMessage.setSessionId(sessionId);
            userMessage.setUserId(userId);
            userMessage.setRole("user");
            userMessage.setContent(content);
            userMessage.setSubjectId(subjectDecision.subjectId());
            userMessage.setSubjectSource(subjectDecision.subjectSource());
            qaMessageMapper.insert(userMessage);
            return userMessage;
        });
    }

    private QaMessage saveAssistantMessageAndSession(Long userId,
                                                     QaSession session,
                                                     String content,
                                                     SubjectDecision subjectDecision,
                                                     String topic,
                                                     String modelName,
                                                     String answer,
                                                     LocalDateTime now) {
        return transactionTemplate.execute(status -> {
            QaMessage assistantMessage = new QaMessage();
            assistantMessage.setSessionId(session.getId());
            assistantMessage.setUserId(userId);
            assistantMessage.setRole("assistant");
            assistantMessage.setContent(answer);
            assistantMessage.setModelName(modelName);
            assistantMessage.setSubjectId(subjectDecision.subjectId());
            assistantMessage.setSubjectSource(subjectDecision.subjectSource());
            qaMessageMapper.insert(assistantMessage);

            session.setSubjectId(subjectDecision.subjectId());
            session.setSubjectSource(subjectDecision.subjectSource());
            session.setTitle(buildSessionTitle(session.getTitle(), content));
            session.setLastMessageAt(now);
            qaSessionMapper.updateById(session);

            recordStudyAction(userId, session.getId(), assistantMessage.getId(), subjectDecision, topic, modelName, countUserMessages(session.getId()));
            return assistantMessage;
        });
    }

    private List<QaMessage> loadContextMessages(Long sessionId) {
        return qaMessageMapper.selectList(new LambdaQueryWrapper<QaMessage>()
                .eq(QaMessage::getSessionId, sessionId)
                .orderByDesc(QaMessage::getId)
                .last("limit " + CONTEXT_MESSAGE_LIMIT));
    }

    private QaSessionMessageResult buildSessionMessageResult(QaSession session,
                                                             SubjectDecision subjectDecision,
                                                             QaMessage userMessage,
                                                             QaMessage assistantMessage,
                                                             boolean includeMessages) {
        Map<Long, Subject> subjectMap = buildSubjectMap();
        String subjectName = getSubjectName(subjectMap, session.getSubjectId());
        return new QaSessionMessageResult(
                toSessionResponse(session, subjectName),
                toMessageResponse(userMessage, subjectName),
                toMessageResponse(assistantMessage, subjectName),
                includeMessages ? buildMessageResponses(session.getId(), subjectMap) : null
        );
    }

    private List<QaMessageResponse> buildMessageResponses(Long sessionId, Map<Long, Subject> subjectMap) {
        List<QaMessage> messages = qaMessageMapper.selectList(new LambdaQueryWrapper<QaMessage>()
                .eq(QaMessage::getSessionId, sessionId)
                .orderByAsc(QaMessage::getCreateTime)
                .orderByAsc(QaMessage::getId));
        return messages.stream()
                .map(item -> toMessageResponse(item, getSubjectName(subjectMap, item.getSubjectId())))
                .collect(Collectors.toList());
    }

    private List<AiChatMessage> buildAiMessages(List<QaMessage> historyMessages, ExerciseReviewContext exerciseReviewContext) {
        List<AiChatMessage> messages = new ArrayList<>();
        String exerciseReviewText = buildExerciseReviewContext(exerciseReviewContext);
        if (StringUtils.hasText(exerciseReviewText)) {
            messages.add(new AiChatMessage("user", exerciseReviewText));
        }
        // historyMessages 是按 id 降序取出的最近 N 条，反转后即为时间正序
        List<QaMessage> ordered = new ArrayList<>(historyMessages);
        java.util.Collections.reverse(ordered);
        ordered.stream()
                .map(item -> new AiChatMessage(item.getRole(), item.getContent()))
                .forEach(messages::add);
        return messages;
    }

    private String buildQaSystemPrompt(SubjectDecision subjectDecision, ExerciseReviewContext exerciseReviewContext) {
        StringBuilder builder = new StringBuilder("你是一个面向大学生的AI学习助手，请用中文给出准确、清晰、易读的回答。")
                .append("回答时使用自然的段落格式，避免过度使用列表符号（*、-等），让内容更流畅易读。")
                .append("如果用户继续追问，请结合历史上下文保持连贯，不要重复已知信息。");
        if (StringUtils.hasText(subjectDecision.subjectName())) {
            builder.append("当前学科是【")
                    .append(subjectDecision.subjectName())
                    .append("】，学科来源是")
                    .append(subjectDecision.subjectSource())
                    .append("，回答时优先围绕该学科语境解释。")
                    .append("如果用户问题明显偏离当前学科，也要先指出再回答。");
        } else {
            builder.append("当前学科尚未识别，请先基于用户提问语境理解问题并给出回答。");
        }
        if (exerciseReviewContext != null) {
            builder.append("本轮首条消息附带了一次练习结果复盘上下文。")
                    .append("你必须严格基于提供的试卷结果进行分析，不得编造不存在的题目、得分或评语。")
                    .append("优先输出整体诊断，再归纳错因或失分点，最后给出下一步复习建议。");
        }
        return builder.toString();
    }

    private SubjectDecision resolveSubjectDecision(Long subjectId, String content) {
        if (subjectId != null) {
            Subject subject = subjectService.getEnabledById(subjectId);
            return new SubjectDecision(subject.getId(), subject.getName(), SUBJECT_SOURCE_MANUAL);
        }
        if (!StringUtils.hasText(content)) {
            return new SubjectDecision(null, null, SUBJECT_SOURCE_UNKNOWN);
        }
        List<Subject> subjects = subjectService.listEnabled();
        Subject matchedSubject = matchSubjectByRule(subjects, content);
        if (matchedSubject != null) {
            return new SubjectDecision(matchedSubject.getId(), matchedSubject.getName(), SUBJECT_SOURCE_INFERRED);
        }
        Subject aiInferredSubject = inferSubjectByAi(content);
        if (aiInferredSubject != null) {
            return new SubjectDecision(aiInferredSubject.getId(), aiInferredSubject.getName(), SUBJECT_SOURCE_INFERRED);
        }
        return new SubjectDecision(null, null, SUBJECT_SOURCE_UNKNOWN);
    }

    private Subject matchSubjectByRule(List<Subject> subjects, String content) {
        String normalized = content.toLowerCase(Locale.ROOT);
        for (Subject subject : subjects) {
            if (normalized.contains(subject.getName().toLowerCase(Locale.ROOT))) {
                return subject;
            }
        }
        Map<String, String> keywordMap = new LinkedHashMap<>();
        keywordMap.put("高等数学", "导数,极限,积分,微分,函数,高数,矩阵,线代,概率");
        keywordMap.put("数据结构", "链表,二叉树,图,栈,队列,排序,查找,哈希,递归");
        keywordMap.put("计算机网络", "tcp,udp,http,https,ip,路由,交换机,子网,协议,网络层,传输层");
        for (Subject subject : subjects) {
            String keywordText = keywordMap.get(subject.getName());
            if (!StringUtils.hasText(keywordText)) {
                continue;
            }
            for (String keyword : keywordText.split(",")) {
                if (normalized.contains(keyword.trim().toLowerCase(Locale.ROOT))) {
                    return subject;
                }
            }
        }
        return null;
    }

    private Subject inferSubjectByAi(String content) {
        String inferredName = normalizeAiResult(aiClientService.inferSubjectName(content));
        if (!StringUtils.hasText(inferredName)) {
            return null;
        }
        Subject existing = subjectService.findByName(inferredName);
        if (existing != null) {
            return existing;
        }
        return subjectService.findOrCreate(inferredName);
    }

    private ExerciseReviewContext normalizeExerciseReviewContext(ExerciseReviewContext context, SubjectDecision subjectDecision) {
        if (context == null) {
            return null;
        }
        List<ExerciseReviewQuestionItem> questionResults = context.getQuestionResults();
        if (questionResults == null || questionResults.isEmpty()) {
            return null;
        }
        if (context.getSubjectId() == null) {
            context.setSubjectId(subjectDecision.subjectId());
        }
        if (!StringUtils.hasText(context.getTopic())) {
            context.setTopic(null);
        }
        return context;
    }

    private String buildExerciseReviewContext(ExerciseReviewContext context) {
        if (context == null || context.getQuestionResults() == null || context.getQuestionResults().isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder("以下是本次练习的真实作答结果，请据此复盘：\n");
        builder.append(buildExerciseReviewSummary(context));
        appendQuestionReviewLines(builder, context.getQuestionResults());
        return builder.toString();
    }

    private String buildExerciseReviewSummary(ExerciseReviewContext context) {
        StringBuilder builder = new StringBuilder();
        builder.append("试卷摘要：");
        if (context.getSubjectId() != null) {
            builder.append("subjectId=").append(context.getSubjectId()).append("；");
        }
        if (StringUtils.hasText(context.getTopic())) {
            builder.append("知识点=").append(context.getTopic()).append("；");
        }
        if (StringUtils.hasText(context.getDifficulty())) {
            builder.append("难度=").append(context.getDifficulty()).append("；");
        }
        if (StringUtils.hasText(context.getQuestionType())) {
            builder.append("题型=").append(context.getQuestionType()).append("；");
        }
        if (context.getQuestionCount() != null) {
            builder.append("题量=").append(context.getQuestionCount()).append("；");
        }
        if (context.getCorrectCount() != null && context.getTotalCount() != null && context.getTotalCount() > 0) {
            int accuracy = Math.round((context.getCorrectCount() * 100f) / context.getTotalCount());
            builder.append("答对=").append(context.getCorrectCount()).append("/").append(context.getTotalCount()).append("；");
            builder.append("正确率=").append(accuracy).append("%；");
        }
        builder.append("\n逐题结果：\n");
        return builder.toString();
    }

    private void appendQuestionReviewLines(StringBuilder builder, List<ExerciseReviewQuestionItem> questionResults) {
        selectReviewQuestions(questionResults).forEach(item -> {
            builder.append("第").append(item.getQuestionIndex()).append("题").append("【").append(defaultText(item.getType())).append("】\n");
            builder.append("题干：").append(limitText(item.getStem(), STEM_MAX_LENGTH)).append("\n");
            builder.append("学生答案：").append(defaultText(item.getUserAnswer())).append("\n");
            builder.append("结果：").append(Boolean.TRUE.equals(item.getCorrect()) ? "正确" : "未答对");
            if (item.getScore() != null) {
                builder.append("，得分=").append(item.getScore());
            }
            builder.append("\n");
            if (StringUtils.hasText(item.getCorrectAnswer())) {
                builder.append("标准答案：").append(limitText(item.getCorrectAnswer(), ANALYSIS_MAX_LENGTH)).append("\n");
            }
            if (StringUtils.hasText(item.getReferenceAnswer())) {
                builder.append("参考答案：").append(limitText(item.getReferenceAnswer(), ANALYSIS_MAX_LENGTH)).append("\n");
            }
            if (StringUtils.hasText(item.getAnalysis())) {
                builder.append("解析：").append(limitText(item.getAnalysis(), ANALYSIS_MAX_LENGTH)).append("\n");
            }
            if (StringUtils.hasText(item.getComment())) {
                builder.append("评语：").append(limitText(item.getComment(), COMMENT_MAX_LENGTH)).append("\n");
            }
            builder.append("---\n");
        });
    }

    private List<ExerciseReviewQuestionItem> selectReviewQuestions(List<ExerciseReviewQuestionItem> questionResults) {
        return questionResults.stream()
                .sorted((left, right) -> compareReviewPriority(left, right))
                .limit(EXERCISE_REVIEW_DETAIL_LIMIT)
                .sorted((left, right) -> Integer.compare(safeInt(left.getQuestionIndex()), safeInt(right.getQuestionIndex())))
                .collect(Collectors.toList());
    }

    private int compareReviewPriority(ExerciseReviewQuestionItem left, ExerciseReviewQuestionItem right) {
        int priorityCompare = Integer.compare(reviewPriority(left), reviewPriority(right));
        if (priorityCompare != 0) {
            return priorityCompare;
        }
        int scoreCompare = Integer.compare(safeInt(left.getScore()), safeInt(right.getScore()));
        if (scoreCompare != 0) {
            return scoreCompare;
        }
        return Integer.compare(safeInt(left.getQuestionIndex()), safeInt(right.getQuestionIndex()));
    }

    private int reviewPriority(ExerciseReviewQuestionItem item) {
        boolean wrong = !Boolean.TRUE.equals(item.getCorrect());
        boolean essay = "简答题".equals(item.getType());
        if (wrong && essay) {
            return 0;
        }
        if (wrong) {
            return 1;
        }
        if (essay) {
            return 2;
        }
        return 3;
    }

    private int safeInt(Integer value) {
        return value == null ? Integer.MAX_VALUE : value;
    }

    private String limitText(String value, int maxLength) {
        String normalized = defaultText(value);
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength) + "...";
    }

    private String defaultText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "-";
    }

    private String resolveTopic(SubjectDecision subjectDecision, String content) {
        if (subjectDecision.subjectId() == null || !StringUtils.hasText(subjectDecision.subjectName()) || !StringUtils.hasText(content)) {
            return null;
        }
        String inferredTopic = normalizeAiResult(aiClientService.inferKnowledgePoint(subjectDecision.subjectName(), content));
        if (!StringUtils.hasText(inferredTopic)) {
            return null;
        }
        KnowledgePoint existing = knowledgePointService.findBySubjectAndName(subjectDecision.subjectId(), inferredTopic);
        if (existing != null) {
            return existing.getName();
        }
        return knowledgePointService.findOrCreate(subjectDecision.subjectId(), inferredTopic).getName();
    }

    private String normalizeAiResult(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim()
                .replace("```", "")
                .replace("\"", "")
                .replace("“", "")
                .replace("”", "");
        if (!StringUtils.hasText(normalized) || "UNKNOWN".equalsIgnoreCase(normalized)) {
            return null;
        }
        return normalized;
    }

    private String buildSessionTitle(String currentTitle, String content) {
        if (StringUtils.hasText(currentTitle) && !"新对话".equals(currentTitle)) {
            return currentTitle;
        }
        String normalized = content == null ? "" : content.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= 20) {
            return normalized;
        }
        return normalized.substring(0, 20) + "...";
    }

    private void recordStudyAction(Long userId,
                                   Long sessionId,
                                   Long assistantMessageId,
                                   SubjectDecision subjectDecision,
                                   String topic,
                                   String modelName,
                                   int messageCount) {
        StudyRecord studyRecord = new StudyRecord();
        studyRecord.setUserId(userId);
        studyRecord.setBizType("QA_CHAT");
        studyRecord.setBizId(assistantMessageId != null ? assistantMessageId : sessionId);
        studyRecord.setActionDesc("学习问答");
        studyRecord.setMetadataJson(buildStudyMetadata(sessionId, subjectDecision, topic, modelName, messageCount));
        studyRecordService.save(studyRecord);
    }

    private String buildStudyMetadata(Long sessionId, SubjectDecision subjectDecision, String topic, String modelName, int messageCount) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("sessionId", sessionId);
        metadata.put("subjectId", subjectDecision.subjectId());
        metadata.put("subjectName", subjectDecision.subjectName());
        metadata.put("subjectSource", subjectDecision.subjectSource());
        metadata.put("topic", topic);
        metadata.put("messageCount", messageCount);
        metadata.put("modelName", modelName);
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(500, "学习记录元数据序列化失败");
        }
    }

    private int countUserMessages(Long sessionId) {
        Long count = qaMessageMapper.selectCount(new LambdaQueryWrapper<QaMessage>()
                .eq(QaMessage::getSessionId, sessionId)
                .eq(QaMessage::getRole, "user"));
        return count == null ? 0 : count.intValue();
    }

    private Map<Long, Subject> buildSubjectMap() {
        return subjectService.listEnabled().stream().collect(Collectors.toMap(Subject::getId, item -> item));
    }

    private String getSubjectName(Map<Long, Subject> subjectMap, Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        Subject subject = subjectMap.get(subjectId);
        return subject == null ? null : subject.getName();
    }

    private QaSessionResponse toSessionResponse(QaSession session, String subjectName) {
        return new QaSessionResponse(
                session.getId(),
                session.getSubjectId(),
                subjectName,
                session.getSubjectSource(),
                session.getTitle(),
                session.getLastMessageAt(),
                session.getCreateTime()
        );
    }

    private QaMessageResponse toMessageResponse(QaMessage message, String subjectName) {
        return new QaMessageResponse(
                message.getId(),
                message.getSessionId(),
                message.getRole(),
                message.getContent(),
                message.getModelName(),
                message.getSubjectId(),
                subjectName,
                message.getSubjectSource(),
                message.getCreateTime()
        );
    }

    private record SubjectDecision(Long subjectId, String subjectName, String subjectSource) {
    }
}
