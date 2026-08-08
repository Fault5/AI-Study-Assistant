package com.example.aistudyassistant.modules.exercise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.exercise.dto.ExercisePaperResponse;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiJsonParser;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseAnswerItemRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseEssayEvaluationResult;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseGenerateResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseQuestionResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseQuestionResultResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecommendResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecordExportRow;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseRecordResponse;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseSubmitRequest;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseSubmitResponse;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.entity.QuestionBank;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.exercise.mapper.QuestionBankMapper;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.service.KnowledgePointService;
import com.example.aistudyassistant.modules.plan.event.ExerciseSubmittedEvent;
import com.example.aistudyassistant.modules.points.service.PointsService;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.example.aistudyassistant.modules.wrongquestion.service.WrongQuestionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ExerciseService {

    private static final Logger log = LoggerFactory.getLogger(ExerciseService.class);
    private static final String TYPE_CHOICE = "选择题";
    private static final String TYPE_JUDGMENT = "判断题";
    private static final String TYPE_BLANK = "填空题";
    private static final String TYPE_ESSAY = "简答题";

    private final AiClientService aiClientService;
    private final AiJsonParser aiJsonParser;
    private final SubjectService subjectService;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final QuestionBankMapper questionBankMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final WrongQuestionService wrongQuestionService;
    private final StudyRecordService studyRecordService;
    private final PointsService pointsService;
    private final AchievementService achievementService;
    private final ObjectMapper objectMapper;
    private final KnowledgePointService knowledgePointService;
    private final QuestionBankService questionBankService;
    private final ApplicationEventPublisher eventPublisher;

    public ExerciseService(AiClientService aiClientService,
                           AiJsonParser aiJsonParser,
                           SubjectService subjectService,
                           ExerciseRecordMapper exerciseRecordMapper,
                           QuestionBankMapper questionBankMapper,
                           WrongQuestionMapper wrongQuestionMapper,
                           WrongQuestionService wrongQuestionService,
                           StudyRecordService studyRecordService,
                           PointsService pointsService,
                           AchievementService achievementService,
                           ObjectMapper objectMapper,
                           KnowledgePointService knowledgePointService,
                           QuestionBankService questionBankService,
                           ApplicationEventPublisher eventPublisher) {
        this.aiClientService = aiClientService;
        this.aiJsonParser = aiJsonParser;
        this.subjectService = subjectService;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.questionBankMapper = questionBankMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.wrongQuestionService = wrongQuestionService;
        this.studyRecordService = studyRecordService;
        this.pointsService = pointsService;
        this.achievementService = achievementService;
        this.objectMapper = objectMapper;
        this.knowledgePointService = knowledgePointService;
        this.questionBankService = questionBankService;
        this.eventPublisher = eventPublisher;
    }

    public ExerciseGenerateResponse generate(Long userId, ExerciseGenerateRequest request) {
        Subject subject = subjectService.getEnabledById(request.getSubjectId());
        String topic = requireText(request.getTopic(), "知识点不能为空");
        String questionType = requireText(request.getQuestionType(), "题型不能为空");
        String difficulty = requireText(request.getDifficulty(), "难度不能为空");
        if (request.getQuestionCount() == null || request.getQuestionCount() < 1) {
            request.setQuestionCount(5);
        }
        if (request.getQuestionCount() > 50) {
            request.setQuestionCount(50);
        }
        Integer questionCount = request.getQuestionCount();
        String mode = request.getMode();
        Integer timeLimitSeconds = request.getTimeLimitSeconds();
        List<String> questionTypes = normalizeQuestionTypes(request.getQuestionTypes(), questionType);

        List<ExerciseQuestionResponse> questions;

        if ("WEAK".equals(mode)) {
            questions = generateWeakQuestions(userId, subject, topic, questionType, difficulty, questionCount);
        } else if (questionTypes.size() > 1) {
            questions = generateMixedQuestions(subject, topic, questionTypes, difficulty, questionCount);
            questionType = "混合题型";
        } else {
            String singleType = questionTypes.get(0);
            String aiContent = aiClientService.buildExercisePaper(subject.getName(), topic, singleType, difficulty, questionCount);
            ExercisePaperPayload paperPayload = aiJsonParser.parseWithRetry(
                    aiContent,
                    ExercisePaperPayload.class,
                    () -> aiClientService.buildExercisePaper(subject.getName(), topic, singleType, difficulty, questionCount),
                    "AI返回内容不是合法练习JSON，请重试");
            questions = normalizeGeneratedQuestions(paperPayload, singleType, questionCount);
            questionType = singleType;
        }

        // 题库沉淀：把生成出的题目写入 question_bank（按题干 MD5 去重），并回填 questionId
        Long kpId = resolveKnowledgePointId(subject.getId(), topic);
        for (ExerciseQuestionResponse q : questions) {
            Long bankId = questionBankService.saveGeneratedQuestion(subject.getId(), kpId, q.getType(), difficulty, q);
            if (bankId != null) {
                q.setQuestionId(bankId);
            }
        }

        ExerciseGenerateResponse response = new ExerciseGenerateResponse();
        response.setSubjectId(subject.getId());
        response.setSubjectName(subject.getName());
        response.setTopic(topic);
        response.setQuestionType(questionType);
        response.setQuestionTypes(questionTypes);
        response.setDifficulty(difficulty);
        response.setQuestionCount(questionCount);
        response.setRecommendedDifficultyDistribution(defaultDifficultyDistribution(difficulty));
        response.setMode(mode);
        response.setTimeLimitSeconds(timeLimitSeconds);
        response.setQuestions(questions);
        return response;
    }

    public ExerciseRecommendResponse recommend(Long userId, Long subjectId) {
        subjectService.getEnabledById(subjectId);

        // Get wrong question count
        long wrongCount = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getSubjectId, subjectId)
                .eq(WrongQuestion::getMastered, 0));

        // Get recent exercise accuracy
        List<ExerciseRecord> recentRecords = exerciseRecordMapper.selectList(
            new LambdaQueryWrapper<ExerciseRecord>()
                .eq(ExerciseRecord::getUserId, userId)
                .eq(ExerciseRecord::getSubjectId, subjectId)
                .isNotNull(ExerciseRecord::getIsCorrect)
                .orderByDesc(ExerciseRecord::getCreateTime)
                .last("LIMIT 20"));

        double accuracy = recentRecords.isEmpty() ? 0.5 :
            recentRecords.stream().mapToInt(r -> r.getIsCorrect() != null && r.getIsCorrect() == 1 ? 1 : 0).average().orElse(0.5);

        String difficulty;
        String reason;

        if (wrongCount >= 30 || accuracy < 0.4) {
            difficulty = "简单";
            reason = String.format("该学科未掌握错题较多（%d题），近期正确率%.0f%%，建议先降低难度夯实基础。", wrongCount, accuracy * 100);
        } else if (wrongCount >= 10 || accuracy < 0.7) {
            difficulty = "中等";
            reason = String.format("该学科存在一定错题（%d题），近期正确率%.0f%%，建议以中等难度巩固。", wrongCount, accuracy * 100);
        } else {
            difficulty = "困难";
            reason = String.format("该学科掌握较好（%d题未掌握），近期正确率%.0f%%，可挑战更高难度。", wrongCount, accuracy * 100);
        }

        ExerciseRecommendResponse response = new ExerciseRecommendResponse();
        response.setRecommendedQuestionTypes(List.of(TYPE_CHOICE, TYPE_BLANK, TYPE_ESSAY));
        response.setRecommendedDifficulty(difficulty);
        response.setDifficultyDistribution(defaultDifficultyDistribution(difficulty));
        response.setReason(reason);
        return response;
    }

    private List<String> normalizeQuestionTypes(List<String> questionTypes, String fallbackType) {
        Set<String> normalized = new LinkedHashSet<>();
        if (questionTypes != null) {
            questionTypes.stream().filter(StringUtils::hasText).map(String::trim).forEach(normalized::add);
        }
        if (normalized.isEmpty()) {
            normalized.add(fallbackType);
        }
        return new ArrayList<>(normalized);
    }

    private Map<String, Integer> defaultDifficultyDistribution(String difficulty) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if ("简单".equals(difficulty)) {
            map.put("简单", 60);
            map.put("中等", 30);
            map.put("困难", 10);
        } else if ("困难".equals(difficulty)) {
            map.put("简单", 10);
            map.put("中等", 30);
            map.put("困难", 60);
        } else {
            map.put("简单", 20);
            map.put("中等", 60);
            map.put("困难", 20);
        }
        return map;
    }

    private List<ExerciseQuestionResponse> generateMixedQuestions(Subject subject,
                                                                  String topic,
                                                                  List<String> questionTypes,
                                                                  String difficulty,
                                                                  Integer questionCount) {
        List<ExerciseQuestionResponse> merged = new ArrayList<>();
        int typeCount = questionTypes.size();
        int baseCount = Math.max(1, questionCount / typeCount);
        int remain = questionCount;
        for (int i = 0; i < typeCount; i++) {
            String type = questionTypes.get(i);
            int currentCount = (i == typeCount - 1) ? remain : Math.min(remain, baseCount);
            remain -= currentCount;
            if (currentCount <= 0) {
                continue;
            }
            String aiContent = aiClientService.buildExercisePaper(subject.getName(), topic, type, difficulty, currentCount);
            ExercisePaperPayload paperPayload = aiJsonParser.parseWithRetry(
                    aiContent,
                    ExercisePaperPayload.class,
                    () -> aiClientService.buildExercisePaper(subject.getName(), topic, type, difficulty, currentCount),
                    "AI返回内容不是合法练习JSON，请重试");
            merged.addAll(normalizeGeneratedQuestions(paperPayload, type, currentCount));
        }

        for (int i = 0; i < merged.size(); i++) {
            merged.get(i).setIndex(i + 1);
        }
        return merged;
    }

    private List<ExerciseQuestionResponse> generateWeakQuestions(Long userId, Subject subject, String topic,
                                                                String questionType, String difficulty,
                                                                Integer questionCount) {
        List<WrongQuestion> weakQuestions = wrongQuestionMapper.selectList(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0)
                        .eq(WrongQuestion::getSubjectId, subject.getId())
                        .orderByDesc(WrongQuestion::getWrongCount)
                        .last("LIMIT " + questionCount));

        List<ExerciseQuestionResponse> questions = new ArrayList<>();
        for (int i = 0; i < weakQuestions.size(); i++) {
            WrongQuestion wq = weakQuestions.get(i);
            ExerciseQuestionResponse q = new ExerciseQuestionResponse();
            q.setIndex(i + 1);
            q.setType(wq.getQuestionType() != null ? wq.getQuestionType() : questionType);
            q.setStem(wq.getQuestionStem());
            q.setCorrectAnswer(wq.getCorrectAnswer());
            q.setAnalysis(wq.getAnalysis());
            questions.add(q);
        }
        return questions;
    }

    public List<ExerciseRecordResponse> listMine(Long userId) {
        LambdaQueryWrapper<ExerciseRecord> queryWrapper = new LambdaQueryWrapper<ExerciseRecord>()
                .eq(ExerciseRecord::getUserId, userId)
                .orderByDesc(ExerciseRecord::getCreateTime)
                .orderByDesc(ExerciseRecord::getId);
        return exerciseRecordMapper.selectList(queryWrapper)
                .stream()
                .map(this::toRecordResponse)
                .toList();
    }

    public PageResult<ExercisePaperResponse> listPapers(Long userId, int pageNum, int pageSize,
                                                        Long subjectId, String startDate, String endDate) {
        LambdaQueryWrapper<ExerciseRecord> queryWrapper = new LambdaQueryWrapper<ExerciseRecord>()
                .eq(ExerciseRecord::getUserId, userId)
                .eq(subjectId != null, ExerciseRecord::getSubjectId, subjectId)
                .ge(startDate != null, ExerciseRecord::getCreateTime,
                        startDate != null ? LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN) : null)
                .le(endDate != null, ExerciseRecord::getCreateTime,
                        endDate != null ? LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX) : null)
                .orderByAsc(ExerciseRecord::getQuestionIndex);
        List<ExerciseRecord> allRecords = exerciseRecordMapper.selectList(queryWrapper);

        // 按 paperId 分组（老数据无 paperId 则以自身 id 为键）
        Map<Long, List<ExerciseRecord>> byPaper = new LinkedHashMap<>();
        for (ExerciseRecord record : allRecords) {
            Long key = record.getPaperId() != null ? record.getPaperId() : record.getId();
            byPaper.computeIfAbsent(key, k -> new ArrayList<>()).add(record);
        }

        // 按 paperId 降序排列（新试卷在前）
        List<Long> sortedKeys = new ArrayList<>(byPaper.keySet());
        sortedKeys.sort((a, b) -> Long.compare(b, a));

        long total = sortedKeys.size();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = (int) Math.min(fromIndex + pageSize, total);

        List<Long> pageKeys = (fromIndex >= total)
                ? new ArrayList<>()
                : sortedKeys.subList(fromIndex, toIndex);

        List<ExercisePaperResponse> papers = new ArrayList<>();
        for (Long paperId : pageKeys) {
            List<ExerciseRecord> paperRecords = byPaper.get(paperId);
            ExerciseRecord first = paperRecords.get(0);
            int correctCount = (int) paperRecords.stream()
                    .filter(r -> r.getIsCorrect() != null && r.getIsCorrect() == 1)
                    .count();
            List<ExerciseRecordResponse> questions = paperRecords.stream()
                    .map(this::toRecordResponse)
                    .toList();
            papers.add(new ExercisePaperResponse(
                    paperId,
                    first.getSubjectName(),
                    first.getTopic(),
                    first.getQuestionType(),
                    first.getDifficulty(),
                    paperRecords.size(),
                    correctCount,
                    first.getCreateTime(),
                    questions
            ));
        }
        return PageResult.of(total, pageSize, pageNum, papers);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_STUDENT_DASHBOARD, key = "#loginUser.userId")
    public ExerciseSubmitResponse submit(LoginUser loginUser, ExerciseSubmitRequest request) {
        Subject subject = subjectService.getEnabledById(request.getSubjectId());
        String topic = requireText(request.getTopic(), "知识点不能为空");
        String questionType = requireText(request.getQuestionType(), "题型不能为空");
        String difficulty = requireText(request.getDifficulty(), "难度不能为空");

        List<ExerciseAnswerItemRequest> answers = request.getAnswers();
        if (answers == null || answers.isEmpty()) {
            throw new BusinessException(400, "提交答案不能为空");
        }
        if (request.getQuestionCount() == null || request.getQuestionCount() != answers.size()) {
            throw new BusinessException(400, "题目数量与提交答案数量不一致");
        }

        List<Long> exerciseIds = new ArrayList<>();
        List<ExerciseQuestionResultResponse> questionResults = new ArrayList<>();
        int correctCount = 0;

        // 解析知识点 ID：一次 submit 对应同一知识点，解析一次即可
        Long kpId = resolveKnowledgePointId(subject.getId(), topic);

        for (ExerciseAnswerItemRequest answerItem : answers) {
            ExerciseEvaluation evaluation = evaluateQuestion(subject, topic, questionType, difficulty, kpId, answerItem, loginUser.getUserId());
            // 回写题库全站正确率（若该题来自题库）
            questionBankService.recordAnswer(answerItem.getQuestionId(), Boolean.TRUE.equals(evaluation.result().getCorrect()));
            exerciseIds.add(evaluation.record().getId());
            questionResults.add(evaluation.result());
            if (Boolean.TRUE.equals(evaluation.result().getCorrect())) {
                correctCount++;
            }
        }

        Long bizId = exerciseIds.isEmpty() ? null : exerciseIds.get(0);

        // 将同批次记录的 paper_id 统一设为第一条记录的 id
        if (bizId != null && !exerciseIds.isEmpty()) {
            exerciseRecordMapper.update(null, new LambdaUpdateWrapper<ExerciseRecord>()
                    .in(ExerciseRecord::getId, exerciseIds)
                    .set(ExerciseRecord::getPaperId, bizId));
        }

        StudyRecord studyRecord = new StudyRecord();
        studyRecord.setUserId(loginUser.getUserId());
        studyRecord.setBizType("EXERCISE_PRACTICE");
        studyRecord.setBizId(bizId);
        studyRecord.setActionDesc("练习作答提交");
        studyRecord.setDurationMinutes(request.getDurationSeconds() != null ? request.getDurationSeconds() / 60 : null);
        studyRecord.setMetadataJson(buildStudyMetadata(subject, topic, questionType, difficulty, request.getQuestionCount(), correctCount));
        studyRecordService.save(studyRecord);

        // 添加练习积分奖励
        pointsService.addPoints(loginUser.getUserId(), 5, "EXERCISE", bizId, "完成练习奖励");

        // 检查练习成就
        int exerciseCount = studyRecordService.countExerciseRecords(loginUser.getUserId());
        achievementService.checkExerciseAchievements(loginUser.getUserId(), exerciseCount);

        // 检查连续学习成就
        int streakDays = studyRecordService.calculateConsecutiveDays(loginUser.getUserId());
        achievementService.checkStreakAchievements(loginUser.getUserId(), streakDays);

        // 发布练习提交事件：驱动每日计划回写（若本次提交关联了 planItemId）
        eventPublisher.publishEvent(new ExerciseSubmittedEvent(
                loginUser.getUserId(),
                request.getPlanItemId(),
                bizId,
                kpId,
                request.getQuestionCount(),
                correctCount,
                request.getDurationSeconds()));

        return new ExerciseSubmitResponse(exerciseIds, request.getQuestionCount(), correctCount, questionResults);
    }

    private ExerciseEvaluation evaluateQuestion(Subject subject,
                                                String topic,
                                                String expectedQuestionType,
                                                String difficulty,
                                                Long kpId,
                                                ExerciseAnswerItemRequest answerItem,
                                                Long userId) {
        Integer questionIndex = answerItem.getQuestionIndex();
        if (questionIndex == null) {
            throw new BusinessException(400, "题号不能为空");
        }
        String type = requireText(answerItem.getType(), "题型不能为空");
        if (!"混合题型".equals(expectedQuestionType) && !expectedQuestionType.equals(type)) {
            throw new BusinessException(400, "提交题型与试卷配置不一致");
        }
        String stem = requireText(answerItem.getStem(), "题干不能为空");
        String userAnswer = requireText(answerItem.getUserAnswer(), "作答不能为空");

        String correctAnswer = null;
        String referenceAnswer = null;
        String analysis = null;
        String comment = null;
        Integer score = null;
        boolean correct;

        // 服务端判题：题目来自题库（questionId 非空）时，正确答案与解析以题库为准，
        // 不信任客户端提交的 correctAnswer / referenceAnswer（防篡改刷正确率）
        QuestionBank bank = answerItem.getQuestionId() != null
                ? questionBankMapper.selectById(answerItem.getQuestionId()) : null;

        if (TYPE_ESSAY.equals(type)) {
            if (bank != null && StringUtils.hasText(bank.getCorrectAnswer())) {
                referenceAnswer = bank.getCorrectAnswer();
            } else {
                referenceAnswer = requireText(answerItem.getReferenceAnswer(), "简答题参考答案不能为空");
            }
            ExerciseEssayEvaluationResult evaluationResult = evaluateEssay(subject, topic, difficulty, stem, referenceAnswer, userAnswer);
            score = evaluationResult.getScore() == null ? 0 : evaluationResult.getScore();
            correct = Boolean.TRUE.equals(evaluationResult.getCorrect());
            comment = safeTrim(evaluationResult.getComment());
            analysis = StringUtils.hasText(evaluationResult.getAnalysis()) ? evaluationResult.getAnalysis().trim() : comment;
            correctAnswer = referenceAnswer;
        } else {
            if (bank != null && StringUtils.hasText(bank.getCorrectAnswer())) {
                correctAnswer = bank.getCorrectAnswer();
                analysis = StringUtils.hasText(bank.getAnalysis())
                        ? bank.getAnalysis()
                        : requireText(answerItem.getAnalysis(), "解析不能为空");
            } else {
                correctAnswer = requireText(answerItem.getCorrectAnswer(), "正确答案不能为空");
                analysis = requireText(answerItem.getAnalysis(), "解析不能为空");
            }
            correct = isObjectiveAnswerCorrect(type, correctAnswer, userAnswer, answerItem.getOptions());
            score = correct ? 100 : 0;
        }

        ExerciseRecord record = new ExerciseRecord();
        record.setUserId(userId);
        record.setSubjectId(subject.getId());
        record.setSubjectName(subject.getName());
        record.setTopic(topic);
        record.setKnowledgePointId(kpId);  // 知识点外键，null 表示尚未规范化
        record.setQuestionId(answerItem.getQuestionId());  // 题库外键，null 表示自由/重做路径
        record.setQuestionType(type);
        record.setDifficulty(difficulty);
        record.setElapsedSeconds(answerItem.getElapsedSeconds());  // 单题耗时，供难度校准
        record.setQuestionIndex(questionIndex);
        record.setQuestionStem(stem);
        record.setOptionsJson(writeOptionsJson(answerItem.getOptions()));
        record.setCorrectAnswer(correctAnswer);
        record.setUserAnswer(userAnswer);
        record.setIsCorrect(correct ? 1 : 0);
        record.setAnalysis(analysis);
        record.setScore(score);
        record.setEvaluationComment(comment);
        exerciseRecordMapper.insert(record);

        if (!correct) {
            WrongQuestion wrongQuestion = new WrongQuestion();
            wrongQuestion.setUserId(userId);
            wrongQuestion.setSubjectId(subject.getId());
            wrongQuestion.setSubjectName(subject.getName());
            wrongQuestion.setQuestionType(type);
            // 记录原题知识点与难度，错题重做时据此回填 exercise_record，保证成绩回流到正确的知识点
            wrongQuestion.setTopic(topic);
            wrongQuestion.setDifficulty(difficulty);
            wrongQuestion.setKnowledgePointId(kpId);  // 继承知识点外键，确保重做成绩回流到正确的知识点
            wrongQuestion.setQuestionStem(stem);
            wrongQuestion.setUserAnswer(userAnswer);
            wrongQuestion.setCorrectAnswer(correctAnswer);
            wrongQuestion.setAnalysis(StringUtils.hasText(comment) && TYPE_ESSAY.equals(type) ? comment + "\n" + analysis : analysis);
            wrongQuestion.setMastered(0);
            wrongQuestion.setSourceExerciseId(record.getId());
            wrongQuestionService.createWrongQuestion(wrongQuestion);
        }

        ExerciseQuestionResultResponse result = new ExerciseQuestionResultResponse(
                record.getId(),
                questionIndex,
                type,
                stem,
                userAnswer,
                correct,
                score,
                TYPE_ESSAY.equals(type) ? null : correctAnswer,
                referenceAnswer,
                analysis,
                comment
        );
        return new ExerciseEvaluation(record, result);
    }

    private ExerciseEssayEvaluationResult evaluateEssay(Subject subject,
                                                        String topic,
                                                        String difficulty,
                                                        String stem,
                                                        String referenceAnswer,
                                                        String userAnswer) {
        String aiContent = aiClientService.evaluateEssayAnswer(subject.getName(), topic, difficulty, stem, referenceAnswer, userAnswer);
        ExerciseEssayEvaluationResult result = aiJsonParser.parseWithRetry(
                aiContent,
                ExerciseEssayEvaluationResult.class,
                () -> aiClientService.evaluateEssayAnswer(subject.getName(), topic, difficulty, stem, referenceAnswer, userAnswer),
                "AI返回内容不是合法简答题评分JSON，请重试");

        if (result.getScore() == null) {
            result.setScore(0);
        }
        if (!StringUtils.hasText(result.getAnalysis()) && !StringUtils.hasText(result.getComment())) {
            throw new BusinessException(500, "AI返回的简答题评分结果不完整，请重试");
        }
        if (result.getCorrect() == null) {
            result.setCorrect(result.getScore() >= 60);
        }
        return result;
    }

    private ExerciseRecordResponse toRecordResponse(ExerciseRecord record) {
        List<ExerciseOptionResponse> options = parseOptionsJson(record.getOptionsJson());
        return new ExerciseRecordResponse(
                record.getId(),
                record.getSubjectId(),
                record.getSubjectName(),
                record.getTopic(),
                record.getQuestionType(),
                record.getDifficulty(),
                record.getQuestionIndex(),
                record.getQuestionStem(),
                options,
                record.getCorrectAnswer(),
                record.getUserAnswer(),
                record.getIsCorrect() != null && record.getIsCorrect() == 1,
                record.getAnalysis(),
                record.getScore(),
                record.getEvaluationComment(),
                record.getCreateTime()
        );
    }

    private List<ExerciseOptionResponse> parseOptionsJson(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return null;
        }
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<ExerciseOptionResponse>>() {});
        } catch (Exception e) {
            log.warn("选项 JSON 解析失败: {}", optionsJson, e);
            return null;
        }
    }

    private String buildStudyMetadata(Subject subject,
                                      String topic,
                                      String questionType,
                                      String difficulty,
                                      Integer questionCount,
                                      Integer correctCount) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("subjectId", subject.getId());
        metadata.put("subjectName", subject.getName());
        metadata.put("topic", topic);
        metadata.put("questionType", questionType);
        metadata.put("difficulty", difficulty);
        metadata.put("questionCount", questionCount);
        metadata.put("correctCount", correctCount);
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(500, "学习记录元数据序列化失败");
        }
    }


    private List<ExerciseQuestionResponse> normalizeGeneratedQuestions(ExercisePaperPayload paperPayload,
                                                                       String questionType,
                                                                       Integer questionCount) {
        if (paperPayload == null || paperPayload.questions() == null || paperPayload.questions().isEmpty()) {
            throw new BusinessException(500, "AI未返回有效题目列表");
        }
        if (paperPayload.questions().size() != questionCount) {
            throw new BusinessException(500, "AI返回的题目数量不正确，请重试");
        }
        List<ExerciseQuestionResponse> questions = new ArrayList<>();
        for (int i = 0; i < paperPayload.questions().size(); i++) {
            ExerciseQuestionResponse question = paperPayload.questions().get(i);
            if (question == null) {
                throw new BusinessException(500, "AI返回的题目内容为空，请重试");
            }
            Integer index = question.getIndex() == null ? i + 1 : question.getIndex();
            String type = normalizeGeneratedType(question.getType());
            if (!StringUtils.hasText(type)) {
                type = questionType;
            }
            String stem = requireText(question.getStem(), "AI返回的题干为空，请重试");
            ExerciseQuestionResponse normalized = new ExerciseQuestionResponse();
            normalized.setIndex(index);
            normalized.setType(type);
            normalized.setStem(stem);
            normalized.setOptions(question.getOptions());
            normalized.setCorrectAnswer(safeTrim(question.getCorrectAnswer()));
            normalized.setAnalysis(safeTrim(question.getAnalysis()));
            normalized.setReferenceAnswer(safeTrim(question.getReferenceAnswer()));
            validateGeneratedQuestion(normalized, questionType);
            questions.add(normalized);
        }
        return questions;
    }

    private String normalizeGeneratedType(String rawType) {
        if (!StringUtils.hasText(rawType)) {
            return null;
        }
        String t = rawType.trim().toLowerCase(Locale.ROOT);
        switch (t) {
            case "单选题", "单选", "choice", "single", "single_choice", "single-choice" -> {
                return TYPE_CHOICE;
            }
            case "多选题", "多选", "multiple", "multiple_choice", "multiple-choice" -> {
                return "多选题";
            }
            case "判断题", "判断", "judgment", "judge", "true_false", "true-false", "true or false" -> {
                return TYPE_JUDGMENT;
            }
            case "填空题", "填空", "blank", "fill", "fill_in_blank", "fill-in-blank" -> {
                return TYPE_BLANK;
            }
            case "简答题", "简答", "essay", "short_answer", "short-answer", "问答题", "问答" -> {
                return TYPE_ESSAY;
            }
            default -> {
                return rawType.trim();
            }
        }
    }

    private void validateGeneratedQuestion(ExerciseQuestionResponse question, String expectedType) {        if (!expectedType.equals(question.getType())) {
            throw new BusinessException(500, "AI返回了与所选题型不一致的题目，请重试");
        }
        if (TYPE_CHOICE.equals(expectedType)) {
            if (question.getOptions() == null || question.getOptions().size() != 4) {
                throw new BusinessException(500, "AI返回的选择题选项数量不正确，请重试");
            }
            requireText(question.getCorrectAnswer(), "AI返回的正确答案为空，请重试");
            requireText(question.getAnalysis(), "AI返回的题目解析为空，请重试");
            return;
        }
        if (TYPE_JUDGMENT.equals(expectedType)) {
            String correctAnswer = requireText(question.getCorrectAnswer(), "AI返回的正确答案为空，请重试");
            if (!"正确".equals(correctAnswer) && !"错误".equals(correctAnswer)) {
                throw new BusinessException(500, "AI返回的判断题答案不合法，请重试");
            }
            requireText(question.getAnalysis(), "AI返回的题目解析为空，请重试");
            return;
        }
        if (TYPE_BLANK.equals(expectedType)) {
            requireText(question.getCorrectAnswer(), "AI返回的正确答案为空，请重试");
            requireText(question.getAnalysis(), "AI返回的题目解析为空，请重试");
            return;
        }
        if (TYPE_ESSAY.equals(expectedType)) {
            requireText(question.getReferenceAnswer(), "AI返回的参考答案为空，请重试");
            return;
        }
        throw new BusinessException(400, "不支持的题型");
    }

    private boolean isObjectiveAnswerCorrect(String type, String correctAnswer, String userAnswer,
                                             List<ExerciseOptionResponse> options) {
        // 选择题：题库里正确答案可能是选项内容而非字母（旧数据），统一映射为字母后比较
        String normalizedCorrect = TYPE_CHOICE.equals(type)
                ? choiceLetter(correctAnswer, options)
                : normalizeAnswer(type, correctAnswer);
        String normalizedUser = TYPE_CHOICE.equals(type)
                ? choiceLetter(userAnswer, options)
                : normalizeAnswer(type, userAnswer);
        return normalizedCorrect.equalsIgnoreCase(normalizedUser);
    }

    /** 把选择题答案归一化为选项字母（A/B/C/D）：已是字母原样返回；是选项内容则查下标映射 */
    private String choiceLetter(String answer, List<ExerciseOptionResponse> options) {
        String normalized = answer == null ? "" : answer.trim().toUpperCase(Locale.ROOT);
        if (normalized.matches("[A-D]")) {
            return normalized;
        }
        if (options != null) {
            String content = answer == null ? "" : answer.trim();
            for (int i = 0; i < options.size(); i++) {
                ExerciseOptionResponse option = options.get(i);
                if (option != null && content.equalsIgnoreCase(option.getContent())) {
                    return String.valueOf((char) ('A' + i));
                }
            }
        }
        return normalized;
    }

    private String normalizeAnswer(String type, String answer) {
        if (!StringUtils.hasText(answer)) {
            return "";
        }
        String normalized = answer.trim().replaceAll("\\s+", "");
        if (TYPE_CHOICE.equals(type)) {
            return normalized.toUpperCase(Locale.ROOT);
        }
        return normalized.replace("。", "")
                .replace("，", "")
                .replace("：", "")
                .replace(":", "")
                .replace("；", "")
                .replace(";", "")
                .trim();
    }


    private String writeOptionsJson(List<ExerciseOptionResponse> options) {
        if (options == null || options.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(options);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(500, "题目选项序列化失败");
        }
    }

    private String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(400, message);
        }
        return value.trim();
    }

    public List<ExerciseRecordExportRow> getExportData(Long userId) {
        List<ExerciseRecord> list = exerciseRecordMapper.selectList(
                new LambdaQueryWrapper<ExerciseRecord>()
                        .eq(ExerciseRecord::getUserId, userId)
                        .orderByDesc(ExerciseRecord::getCreateTime));
        return list.stream().map(r -> {
            ExerciseRecordExportRow row = new ExerciseRecordExportRow();
            row.setSubjectName(r.getSubjectName());
            row.setTopic(r.getTopic());
            row.setQuestionType(r.getQuestionType());
            row.setDifficulty(r.getDifficulty());
            row.setQuestionStem(r.getQuestionStem());
            row.setUserAnswer(r.getUserAnswer());
            row.setCorrectAnswer(r.getCorrectAnswer());
            row.setIsCorrect(r.getIsCorrect() != null && r.getIsCorrect() == 1 ? "正确" : "错误");
            row.setScore(r.getScore());
            return row;
        }).collect(Collectors.toList());
    }

    private String safeTrim(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record ExercisePaperPayload(Integer questionCount, List<ExerciseQuestionResponse> questions) {
    }

    private record ExerciseEvaluation(ExerciseRecord record, ExerciseQuestionResultResponse result) {
    }

    /**
     * 将出题时的 topic 文本解析为规范化的知识点 ID。
     * 失败时只记日志，不阻断练习流程——knowledge_point_id 是可选增强字段，不是必需。
     */
    private Long resolveKnowledgePointId(Long subjectId, String topic) {
        try {
            KnowledgePoint kp = knowledgePointService.resolveByText(subjectId, topic);
            return kp != null ? kp.getId() : null;
        } catch (Exception e) {
            log.warn("知识点解析失败，subjectId={} topic={}: {}", subjectId, topic, e.getMessage());
            return null;
        }
    }
}
