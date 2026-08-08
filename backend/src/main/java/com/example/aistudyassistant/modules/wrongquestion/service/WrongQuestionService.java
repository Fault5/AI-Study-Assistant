package com.example.aistudyassistant.modules.wrongquestion.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.util.DigestUtils;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.PageResult;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiJsonParser;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseEssayEvaluationResult;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.points.service.PointsService;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.wrongquestion.dto.WeakPointAnalysisResponse;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionExportRow;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionRedoRequest;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionRedoResponse;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WrongQuestionService {

    private static final Logger log = LoggerFactory.getLogger(WrongQuestionService.class);
    private static final String TYPE_ESSAY = "简答题";
    private static final int[] INTERVALS = {1, 2, 4, 7, 15, 30};
    private static final int EXPORT_LIMIT = 5_000;

    private final WrongQuestionMapper wrongQuestionMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final StudyRecordService studyRecordService;
    private final PointsService pointsService;
    private final AchievementService achievementService;
    private final AiClientService aiClientService;
    private final AiJsonParser aiJsonParser;
    private final ObjectMapper objectMapper;

    public WrongQuestionService(WrongQuestionMapper wrongQuestionMapper,
                                ExerciseRecordMapper exerciseRecordMapper,
                                StudyRecordService studyRecordService,
                                PointsService pointsService,
                                AchievementService achievementService,
                                AiClientService aiClientService,
                                AiJsonParser aiJsonParser,
                                ObjectMapper objectMapper) {
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.studyRecordService = studyRecordService;
        this.pointsService = pointsService;
        this.achievementService = achievementService;
        this.aiClientService = aiClientService;
        this.aiJsonParser = aiJsonParser;
        this.objectMapper = objectMapper;
    }

    public PageResult<WrongQuestionResponse> listMine(Long userId,
                                                      int pageNum,
                                                      int pageSize,
                                                      Long subjectId,
                                                      String questionType,
                                                      Integer mastered) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(subjectId != null, WrongQuestion::getSubjectId, subjectId)
                .eq(StringUtils.hasText(questionType), WrongQuestion::getQuestionType, questionType)
                .eq(mastered != null, WrongQuestion::getMastered, mastered)
                .orderByDesc(WrongQuestion::getCreateTime)
                .orderByDesc(WrongQuestion::getId);

        Page<WrongQuestion> page = wrongQuestionMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(page.getRecords());
        List<WrongQuestionResponse> list = page.getRecords().stream()
                .map(wq -> toResponse(wq, exerciseRecordMap))
                .collect(Collectors.toList());

        return PageResult.of(page.getTotal(), pageSize, pageNum, list);
    }

    public WrongQuestionResponse getMine(Long userId, Long id) {
        WrongQuestion wq = getOwnedWrongQuestion(userId, id);
        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(List.of(wq));
        return toResponse(wq, exerciseRecordMap);
    }

    public List<WrongQuestionResponse> getDueToday(Long userId) {
        List<WrongQuestion> dueList = wrongQuestionMapper.selectList(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0)
                        .isNotNull(WrongQuestion::getNextReviewDate)
                        .le(WrongQuestion::getNextReviewDate, LocalDate.now())
                        .orderByAsc(WrongQuestion::getNextReviewDate));
        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(dueList);
        return dueList.stream()
                .map(wq -> toResponse(wq, exerciseRecordMap))
                .collect(Collectors.toList());
    }

    @Transactional
    @CacheEvict(value = {CacheConfig.CACHE_STUDENT_DASHBOARD, CacheConfig.CACHE_WEAK_POINT_ANALYSIS}, key = "#userId")
    public WrongQuestionResponse updateMastered(Long userId, Long id, Integer mastered) {
        if (mastered == null || (mastered != 0 && mastered != 1)) {
            throw new BusinessException(400, "掌握状态只能为0或1");
        }
        WrongQuestion wrongQuestion = getOwnedWrongQuestion(userId, id);
        wrongQuestion.setMastered(mastered);
        wrongQuestionMapper.updateById(wrongQuestion);

        // 如果标记为已掌握，添加积分并检查成就
        if (mastered == 1) {
            pointsService.addPoints(userId, 3, "WRONG_REVIEW", wrongQuestion.getId(), "掌握错题奖励");

            // 检查错题掌握成就
            long masteredCount = wrongQuestionMapper.selectCount(
                    new LambdaQueryWrapper<WrongQuestion>()
                            .eq(WrongQuestion::getUserId, userId)
                            .eq(WrongQuestion::getMastered, 1));
            achievementService.checkWrongMasterAchievements(userId, (int) masteredCount);
        }

        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(List.of(wrongQuestion));
        return toResponse(wrongQuestion, exerciseRecordMap);
    }

    @Transactional
    @CacheEvict(value = {CacheConfig.CACHE_STUDENT_DASHBOARD, CacheConfig.CACHE_WEAK_POINT_ANALYSIS},
            key = "#wrongQuestion.userId")
    public void createWrongQuestion(WrongQuestion wrongQuestion) {
        String stemMd5 = computeStemMd5(wrongQuestion.getUserId(), wrongQuestion.getQuestionStem(), wrongQuestion.getQuestionType());
        wrongQuestion.setStemMd5(stemMd5);

        WrongQuestion existing = wrongQuestionMapper.selectOne(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, wrongQuestion.getUserId())
                        .eq(WrongQuestion::getStemMd5, stemMd5));

        if (existing != null) {
            // 已存在：累计错误次数，重置为未掌握，更新最新作答，重置复习进度
            wrongQuestionMapper.update(null, new LambdaUpdateWrapper<WrongQuestion>()
                    .eq(WrongQuestion::getId, existing.getId())
                    .set(WrongQuestion::getWrongCount, existing.getWrongCount() == null ? 2 : existing.getWrongCount() + 1)
                    .set(WrongQuestion::getMastered, 0)
                    .set(WrongQuestion::getUserAnswer, wrongQuestion.getUserAnswer())
                    .set(WrongQuestion::getSourceExerciseId, wrongQuestion.getSourceExerciseId())
                    // 补全 topic/difficulty/kp_id：旧数据这些字段为空，再次错时顺带补上
                    .set(StringUtils.hasText(wrongQuestion.getTopic()),
                            WrongQuestion::getTopic, wrongQuestion.getTopic())
                    .set(StringUtils.hasText(wrongQuestion.getDifficulty()),
                            WrongQuestion::getDifficulty, wrongQuestion.getDifficulty())
                    .set(wrongQuestion.getKnowledgePointId() != null,
                            WrongQuestion::getKnowledgePointId, wrongQuestion.getKnowledgePointId())
                    .set(WrongQuestion::getReviewCount, 0)
                    .set(WrongQuestion::getNextReviewDate, LocalDate.now().plusDays(1)));
        } else {
            wrongQuestion.setWrongCount(1);
            wrongQuestion.setReviewCount(0);
            wrongQuestion.setNextReviewDate(LocalDate.now().plusDays(1));
            wrongQuestionMapper.insert(wrongQuestion);
        }
    }

    private String computeStemMd5(Long userId, String questionStem, String questionType) {
        String key = userId + ":" + (questionType == null ? "" : questionType) + ":" + (questionStem == null ? "" : questionStem);
        return DigestUtils.md5DigestAsHex(key.getBytes(StandardCharsets.UTF_8));
    }

    @Transactional
    @CacheEvict(value = {CacheConfig.CACHE_STUDENT_DASHBOARD, CacheConfig.CACHE_WEAK_POINT_ANALYSIS}, key = "#userId")
    public WrongQuestionRedoResponse redo(Long userId, WrongQuestionRedoRequest request) {
        List<Long> ids = request.getIds();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(400, "请选择要重做的题目");
        }

        // 查出所有选中的错题（必须属于当前用户）
        List<WrongQuestion> wrongQuestions = wrongQuestionMapper.selectBatchIds(ids).stream()
                .filter(wq -> userId.equals(wq.getUserId()))
                .collect(Collectors.toList());
        if (wrongQuestions.isEmpty()) {
            throw new BusinessException(400, "未找到有效错题");
        }

        // 查关联的 exercise_record 获取 optionsJson 和 questionType（补全旧数据）
        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(wrongQuestions);

        // 构建答案映射 wrongQuestionId -> userAnswer
        Map<Long, String> answerMap = new HashMap<>();
        if (request.getAnswers() != null) {
            request.getAnswers().forEach(a -> answerMap.put(a.getWrongQuestionId(), a.getUserAnswer()));
        }

        List<WrongQuestionRedoResponse.RedoResultItem> results = new ArrayList<>();
        List<Long> exerciseIds = new ArrayList<>();
        List<ExerciseRecord> pendingRecords = new ArrayList<>();
        int correctCount = 0;
        // 本批是否产生了"复习进度推进"（答对且不是重做已掌握的题）：
        // 只有推进才发积分，堵死"反复重做已掌握错题刷分"的通道
        boolean anyProgress = false;

        for (int i = 0; i < wrongQuestions.size(); i++) {
            WrongQuestion wq = wrongQuestions.get(i);
            String userAnswer = answerMap.getOrDefault(wq.getId(), "");
            String correctAnswer = wq.getCorrectAnswer();
            ExerciseRecord sourceRecord = wq.getSourceExerciseId() != null
                    ? exerciseRecordMap.get(wq.getSourceExerciseId()) : null;
            // 优先用错题自身的 questionType，旧数据为 null 则从关联 exercise_record 补全
            String type = StringUtils.hasText(wq.getQuestionType()) ? wq.getQuestionType()
                    : (sourceRecord != null && StringUtils.hasText(sourceRecord.getQuestionType())
                    ? sourceRecord.getQuestionType() : "选择题");

            String optionsJson = sourceRecord != null ? sourceRecord.getOptionsJson() : null;

            boolean correct;
            int score;
            String evaluationComment = null;
            String analysis = wq.getAnalysis();

            if (TYPE_ESSAY.equals(type)) {
                // 简答题：调 AI 评分
                ExerciseEssayEvaluationResult evalResult = evaluateEssayForRedo(
                        wq.getSubjectName(), wq.getQuestionStem(), correctAnswer, userAnswer);
                score = evalResult.getScore() != null ? evalResult.getScore() : 0;
                correct = Boolean.TRUE.equals(evalResult.getCorrect()) || score >= 60;
                evaluationComment = evalResult.getComment();
                if (StringUtils.hasText(evalResult.getAnalysis())) {
                    analysis = evalResult.getAnalysis();
                }
            } else {
                correct = isAnswerCorrect(type, correctAnswer, userAnswer);
                score = correct ? 100 : 0;
            }

            if (correct) {
                correctCount++;
                boolean alreadyMastered = wq.getMastered() != null && wq.getMastered() == 1;
                if (alreadyMastered) {
                    // 已掌握的错题重做答对：状态保持不变，防止重复练习把掌握状态重置回未掌握
                } else {
                    anyProgress = true;
                    // 推进间隔重复进度
                    int currentReviewCount = wq.getReviewCount() == null ? 0 : wq.getReviewCount();
                    int newReviewCount = currentReviewCount + 1;
                    LambdaUpdateWrapper<WrongQuestion> correctUpdate = new LambdaUpdateWrapper<WrongQuestion>()
                            .eq(WrongQuestion::getId, wq.getId());
                    if (newReviewCount >= INTERVALS.length) {
                        // 已完成所有复习阶段，标记为已掌握
                        correctUpdate.set(WrongQuestion::getMastered, 1)
                                .set(WrongQuestion::getReviewCount, newReviewCount)
                                .set(WrongQuestion::getNextReviewDate, null);
                    } else {
                        correctUpdate.set(WrongQuestion::getMastered, 0)
                                .set(WrongQuestion::getReviewCount, newReviewCount)
                                .set(WrongQuestion::getNextReviewDate, LocalDate.now().plusDays(INTERVALS[newReviewCount]));
                    }
                    wrongQuestionMapper.update(null, correctUpdate);
                }
            } else {
                // 答错：重置复习进度
                wrongQuestionMapper.update(null, new LambdaUpdateWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getId, wq.getId())
                        .set(WrongQuestion::getReviewCount, 0)
                        .set(WrongQuestion::getNextReviewDate, LocalDate.now().plusDays(1))
                        .set(WrongQuestion::getMastered, 0));
            }

            // 构建 ExerciseRecord，先收集，稍后统一插入
            ExerciseRecord record = new ExerciseRecord();
            record.setUserId(userId);
            record.setSubjectId(wq.getSubjectId());
            record.setSubjectName(wq.getSubjectName());
            // 继承原题的 topic 和 difficulty，使重做成绩能正确回流到知识点掌握度
            // 旧数据可能没有 topic，fallback 到"错题重做"
            record.setTopic(StringUtils.hasText(wq.getTopic()) ? wq.getTopic() : "错题重做");
            record.setQuestionType(type);
            record.setDifficulty(StringUtils.hasText(wq.getDifficulty()) ? wq.getDifficulty() : "中等");
            record.setKnowledgePointId(wq.getKnowledgePointId());  // 继承知识点外键
            record.setQuestionIndex(i + 1);
            record.setQuestionStem(wq.getQuestionStem());
            record.setOptionsJson(optionsJson);
            record.setCorrectAnswer(correctAnswer);
            record.setUserAnswer(userAnswer);
            record.setIsCorrect(correct ? 1 : 0);
            record.setAnalysis(analysis);
            record.setScore(score);
            record.setEvaluationComment(evaluationComment);
            pendingRecords.add(record);

            List<ExerciseOptionResponse> options = parseOptionsJson(optionsJson);
            WrongQuestionRedoResponse.RedoResultItem item =
                    new WrongQuestionRedoResponse.RedoResultItem();
            item.setWrongQuestionId(wq.getId());
            item.setQuestionStem(wq.getQuestionStem());
            item.setQuestionType(type);
            item.setOptions(options);
            item.setUserAnswer(userAnswer);
            item.setCorrectAnswer(correctAnswer);
            item.setAnalysis(analysis);
            item.setCorrect(correct);
            // exerciseRecordId 在批量插入后回填
            item.setScore(TYPE_ESSAY.equals(type) ? score : null);
            item.setEvaluationComment(evaluationComment);
            results.add(item);
        }

        // 批量插入 ExerciseRecord
        Db.saveBatch(pendingRecords);
        for (ExerciseRecord record : pendingRecords) {
            exerciseIds.add(record.getId());
        }

        // 回填 exerciseRecordId 到结果项
        for (int i = 0; i < results.size() && i < pendingRecords.size(); i++) {
            results.get(i).setExerciseRecordId(pendingRecords.get(i).getId());
        }

        // 统一设置 paperId 为第一条 exercise_record 的 id
        Long paperId = exerciseIds.isEmpty() ? null : exerciseIds.get(0);
        if (paperId != null) {
            exerciseRecordMapper.update(null, new LambdaUpdateWrapper<ExerciseRecord>()
                    .in(ExerciseRecord::getId, exerciseIds)
                    .set(ExerciseRecord::getPaperId, paperId));
        }

        // 保存学习记录
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("topic", "错题重做");
        metadata.put("questionType", "混合");
        metadata.put("questionCount", wrongQuestions.size());
        metadata.put("correctCount", correctCount);
        StudyRecord studyRecord = new StudyRecord();
        studyRecord.setUserId(userId);
        studyRecord.setBizType("EXERCISE_PRACTICE");
        studyRecord.setBizId(paperId);
        studyRecord.setActionDesc("错题重做提交");
        try {
            studyRecord.setMetadataJson(objectMapper.writeValueAsString(metadata));
        } catch (JsonProcessingException e) {
            studyRecord.setMetadataJson("{}");
        }
        studyRecordService.save(studyRecord);

        // 错题重做积分奖励：仅当本批产生了复习进度推进时才发放
        if (anyProgress) {
            pointsService.addPoints(userId, 3, "EXERCISE", paperId, "错题重做奖励");
        }

        // 检查练习成就
        int exerciseCount = studyRecordService.countExerciseRecords(userId);
        achievementService.checkExerciseAchievements(userId, exerciseCount);

        // 检查错题掌握成就
        long masteredCount = wrongQuestionMapper.selectCount(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 1));
        achievementService.checkWrongMasterAchievements(userId, (int) masteredCount);

        // 检查连续学习成就
        int streakDays = studyRecordService.calculateConsecutiveDays(userId);
        achievementService.checkStreakAchievements(userId, streakDays);

        return new WrongQuestionRedoResponse(wrongQuestions.size(), correctCount, paperId, results);
    }

    private ExerciseEssayEvaluationResult evaluateEssayForRedo(String subjectName,
                                                               String stem,
                                                               String referenceAnswer,
                                                               String userAnswer) {
        if (!StringUtils.hasText(userAnswer)) {
            ExerciseEssayEvaluationResult empty = new ExerciseEssayEvaluationResult();
            empty.setScore(0);
            empty.setCorrect(false);
            empty.setComment("未作答");
            empty.setAnalysis(null);
            return empty;
        }
        String aiContent = aiClientService.evaluateEssayAnswer(
                subjectName, "错题重做", "中等", stem, referenceAnswer, userAnswer);
        ExerciseEssayEvaluationResult result = aiJsonParser.parseWithRetry(
                aiContent,
                ExerciseEssayEvaluationResult.class,
                () -> aiClientService.evaluateEssayAnswer(subjectName, "错题重做", "中等", stem, referenceAnswer, userAnswer),
                "AI评分返回格式异常，请重试");
        if (result.getScore() == null) result.setScore(0);
        if (result.getCorrect() == null) result.setCorrect(result.getScore() >= 60);
        return result;
    }


    private boolean isAnswerCorrect(String type, String correctAnswer, String userAnswer) {
        if (!StringUtils.hasText(userAnswer)) return false;
        String ca = correctAnswer == null ? "" : correctAnswer.trim().replaceAll("\\s+", "");
        String ua = userAnswer.trim().replaceAll("\\s+", "");
        if ("选择题".equals(type)) {
            return ca.equalsIgnoreCase(ua);
        }
        // 判断题、填空题：忽略标点，不区分大小写
        ca = ca.replace("。","").replace("，","").replace("：","").replace(":","").replace("；","").replace(";","");
        ua = ua.replace("。","").replace("，","").replace("：","").replace(":","").replace("；","").replace(";","");
        return ca.equalsIgnoreCase(ua);
    }

    private WrongQuestion getOwnedWrongQuestion(Long userId, Long id) {
        WrongQuestion wrongQuestion = wrongQuestionMapper.selectById(id);
        if (wrongQuestion == null) {
            throw new BusinessException(404, "错题不存在");
        }
        if (!userId.equals(wrongQuestion.getUserId())) {
            throw new BusinessException(403, "无权访问该错题");
        }
        return wrongQuestion;
    }

    /**
     * 批量查询 exercise_record，构建 sourceExerciseId -> ExerciseRecord 的映射
     * 同时提供 optionsJson 和 questionType，用于补全旧错题数据
     */
    private Map<Long, ExerciseRecord> buildExerciseRecordMap(List<WrongQuestion> wrongQuestions) {
        List<Long> exerciseIds = wrongQuestions.stream()
                .map(WrongQuestion::getSourceExerciseId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (exerciseIds.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, ExerciseRecord> map = new HashMap<>();
        exerciseRecordMapper.selectBatchIds(exerciseIds)
                .forEach(er -> map.put(er.getId(), er));
        return map;
    }

    private WrongQuestionResponse toResponse(WrongQuestion item, Map<Long, ExerciseRecord> exerciseRecordMap) {
        ExerciseRecord er = item.getSourceExerciseId() != null
                ? exerciseRecordMap.get(item.getSourceExerciseId()) : null;
        String optionsJson = er != null ? er.getOptionsJson() : null;
        // 旧数据 questionType 为 null 时，从关联的 exercise_record 补全
        String questionType = StringUtils.hasText(item.getQuestionType()) ? item.getQuestionType()
                : (er != null ? er.getQuestionType() : null);
        return new WrongQuestionResponse(
                item.getId(),
                item.getSubjectId(),
                item.getSubjectName(),
                questionType,
                item.getQuestionStem(),
                parseOptionsJson(optionsJson),
                item.getUserAnswer(),
                item.getCorrectAnswer(),
                item.getAnalysis(),
                item.getMastered(),
                item.getWrongCount() == null ? 1 : item.getWrongCount(),
                item.getReviewCount() == null ? 0 : item.getReviewCount(),
                item.getNextReviewDate(),
                item.getSourceExerciseId(),
                item.getCreateTime()
        );
    }

    @Cacheable(value = CacheConfig.CACHE_WEAK_POINT_ANALYSIS, key = "#userId")
    public WeakPointAnalysisResponse analyzeWeakPoints(Long userId) {
        List<WeakPointAnalysisResponse.SubjectWeakPoint> subjectDist = wrongQuestionMapper.countBySubjectName(userId, 0).stream()
                .map(row -> {
                    WeakPointAnalysisResponse.SubjectWeakPoint point = new WeakPointAnalysisResponse.SubjectWeakPoint();
                    point.setSubjectName(row.getName());
                    point.setWrongCount(row.getCount());
                    return point;
                })
                .toList();

        List<WeakPointAnalysisResponse.TypeWeakPoint> typeDist = wrongQuestionMapper.countByQuestionType(userId, 0).stream()
                .map(row -> {
                    WeakPointAnalysisResponse.TypeWeakPoint point = new WeakPointAnalysisResponse.TypeWeakPoint();
                    point.setQuestionType(row.getName());
                    point.setWrongCount(row.getCount());
                    return point;
                })
                .toList();

        int totalWrongCount = subjectDist.stream().mapToInt(item -> (int) item.getWrongCount()).sum();
        String prompt = buildWeakPointPrompt(subjectDist, typeDist, totalWrongCount);
        String aiAdvice;
        try {
            aiAdvice = aiClientService.chat(prompt);
        } catch (Exception e) {
            aiAdvice = "暂时无法获取AI建议，请稍后重试。";
        }

        WeakPointAnalysisResponse response = new WeakPointAnalysisResponse();
        response.setSubjectDistribution(subjectDist);
        response.setTypeDistribution(typeDist);
        response.setAiAdvice(aiAdvice);
        return response;
    }

    private String buildWeakPointPrompt(List<WeakPointAnalysisResponse.SubjectWeakPoint> subjectDist,
                                        List<WeakPointAnalysisResponse.TypeWeakPoint> typeDist,
                                        int total) {
        StringBuilder subjects = new StringBuilder();
        for (WeakPointAnalysisResponse.SubjectWeakPoint sp : subjectDist) {
            subjects.append(sp.getSubjectName()).append(":").append(sp.getWrongCount()).append("题 ");
        }
        StringBuilder types = new StringBuilder();
        for (WeakPointAnalysisResponse.TypeWeakPoint tp : typeDist) {
            types.append(tp.getQuestionType()).append(":").append(tp.getWrongCount()).append("题 ");
        }
        return String.format(
                "用户共有%d道错题，按学科分布：%s，按题型分布：%s。请给出简短的学习建议（100字以内），指出最需要加强的领域。",
                total, subjects.toString().trim(), types.toString().trim());
    }

    public List<WrongQuestionExportRow> getExportData(Long userId) {
        return getExportData(userId, null, null, null, false);
    }

    public List<WrongQuestionExportRow> getExportData(Long userId,
                                                      Long subjectId,
                                                      String questionType,
                                                      Integer mastered,
                                                      boolean dueToday) {
        List<WrongQuestion> list = queryForExport(userId, subjectId, questionType, mastered, dueToday);
        return list.stream().map(item -> {
            WrongQuestionExportRow row = new WrongQuestionExportRow();
            row.setSubjectName(item.getSubjectName());
            row.setQuestionType(item.getQuestionType());
            row.setQuestionStem(item.getQuestionStem());
            row.setUserAnswer(item.getUserAnswer());
            row.setCorrectAnswer(item.getCorrectAnswer());
            row.setAnalysis(item.getAnalysis());
            row.setWrongCount(item.getWrongCount());
            row.setMastered(item.getMastered() != null && item.getMastered() == 1 ? "是" : "否");
            return row;
        }).toList();
    }

    public List<WrongQuestionResponse> listForExport(Long userId,
                                                     Long subjectId,
                                                     String questionType,
                                                     Integer mastered,
                                                     boolean dueToday) {
        List<WrongQuestion> list = queryForExport(userId, subjectId, questionType, mastered, dueToday);
        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(list);
        return list.stream().map(item -> toResponse(item, exerciseRecordMap)).toList();
    }

    private List<WrongQuestion> queryForExport(Long userId,
                                               Long subjectId,
                                               String questionType,
                                               Integer mastered,
                                               boolean dueToday) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(subjectId != null, WrongQuestion::getSubjectId, subjectId)
                .eq(StringUtils.hasText(questionType), WrongQuestion::getQuestionType, questionType)
                .eq(mastered != null, WrongQuestion::getMastered, mastered)
                .orderByDesc(WrongQuestion::getCreateTime)
                .last("LIMIT " + EXPORT_LIMIT);
        if (dueToday) {
            wrapper.eq(WrongQuestion::getMastered, 0)
                    .isNotNull(WrongQuestion::getNextReviewDate)
                    .le(WrongQuestion::getNextReviewDate, LocalDate.now());
        }
        return wrongQuestionMapper.selectList(wrapper);
    }

    public List<Map<String, String>> generateFlashcards(Long userId, Long subjectId) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getMastered, 0)
                .eq(subjectId != null, WrongQuestion::getSubjectId, subjectId)
                .orderByDesc(WrongQuestion::getWrongCount)
                .last("LIMIT 10");
        List<WrongQuestion> wrongQuestions = wrongQuestionMapper.selectList(wrapper);

        if (wrongQuestions.isEmpty()) {
            return List.of();
        }

        StringBuilder prompt = new StringBuilder("请根据以下错题，为每道题生成一张学习闪卡。闪卡正面是题目（不含答案），背面是正确答案和简要解析。\n\n");
        for (int i = 0; i < wrongQuestions.size(); i++) {
            WrongQuestion wq = wrongQuestions.get(i);
            prompt.append("题目").append(i + 1).append("：").append(wq.getQuestionStem()).append("\n");
            if (StringUtils.hasText(wq.getCorrectAnswer())) {
                prompt.append("正确答案：").append(wq.getCorrectAnswer()).append("\n");
            }
            prompt.append("\n");
        }
        prompt.append("请输出JSON数组，每个元素包含\"front\"（闪卡正面）和\"back\"（闪卡背面）字段。只输出JSON，不要其他内容。");

        try {
            String aiContent = aiClientService.chat(prompt.toString());
            // 提取首个 [ 到末尾 ] 的子串，避免 AI 返回多余文本导致解析失败
            String jsonStr = extractJsonArray(aiContent);
            List<Map<String, String>> flashcards = objectMapper.readValue(
                jsonStr,
                new TypeReference<List<Map<String, String>>>() {});
            return flashcards;
        } catch (Exception e) {
            log.warn("闪卡生成失败", e);
            return wrongQuestions.stream().map(wq -> {
                Map<String, String> card = new LinkedHashMap<>();
                card.put("front", wq.getQuestionStem());
                card.put("back", "答案：" + (wq.getCorrectAnswer() != null ? wq.getCorrectAnswer() : "见解析")
                        + "\n" + (wq.getAnalysis() != null ? wq.getAnalysis() : ""));
                return card;
            }).toList();
        }
    }

    private List<ExerciseOptionResponse> parseOptionsJson(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return null;
        }
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<ExerciseOptionResponse>>() {});
        } catch (Exception e) {
            log.warn("选项 JSON 解析失败", e);
            return null;
        }
    }

    /**
     * 从 AI 返回内容中提取 JSON 数组子串，处理 markdown 代码块和多余文本
     */
    private String extractJsonArray(String content) {
        if (!StringUtils.hasText(content)) {
            return "[]";
        }
        String cleaned = content.trim();
        // 去除 markdown 代码块标记
        cleaned = cleaned.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
        int start = cleaned.indexOf('[');
        int end = cleaned.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 1);
        }
        return cleaned;
    }
}
