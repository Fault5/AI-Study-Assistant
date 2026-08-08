package com.example.aistudyassistant.modules.goal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalUpsertRequest;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.mapper.KnowledgePointMapper;
import com.example.aistudyassistant.modules.mastery.dto.TopicMastery;
import com.example.aistudyassistant.modules.mastery.service.KnowledgeMasteryService;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 学习目标服务：支持一个用户同时存在多个"分数目标"（不同科目/不同截止日）。
 *
 * <p>核心能力是分数预估：把目标科目下各知识点的掌握度（{@link KnowledgeMasteryService}）
 * 按考试分值权重 {@code exam_weight} 加权，折算成 0~100 的预估分，从而量化
 * "离目标还差多少分、哪个知识点拖分最多"。
 *
 * <pre>
 * estimatedScore = Σ(kp.examWeight × mastery(kp)) / Σ(kp.examWeight) × 100
 * gap           = targetScore − estimatedScore
 * </pre>
 *
 * <p>旧的"每周练习数/每周时长"目标字段保留兼容，但不再是主模型。
 */
@Service
public class LearningGoalService {

    private final LearningGoalMapper learningGoalMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final KnowledgeMasteryService masteryService;

    /** 每用户互斥锁：upsert 是"查 ACTIVE 目标→改或建"，并发时可能建出两个 ACTIVE 目标 */
    private final Map<Long, Object> userLocks = new ConcurrentHashMap<>();

    public LearningGoalService(LearningGoalMapper learningGoalMapper,
                               ExerciseRecordMapper exerciseRecordMapper,
                               StudyRecordMapper studyRecordMapper,
                               KnowledgePointMapper knowledgePointMapper,
                               KnowledgeMasteryService masteryService) {
        this.learningGoalMapper = learningGoalMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.studyRecordMapper = studyRecordMapper;
        this.knowledgePointMapper = knowledgePointMapper;
        this.masteryService = masteryService;
    }

    /** 用户所有 ACTIVE 目标 */
    public List<LearningGoalResponse> listMyGoals(Long userId) {
        return learningGoalMapper.selectList(new LambdaQueryWrapper<LearningGoal>()
                        .eq(LearningGoal::getUserId, userId)
                        .eq(LearningGoal::getStatus, "ACTIVE")
                        .orderByAsc(LearningGoal::getTargetDate))
                .stream()
                .map(goal -> toResponse(userId, goal))
                .collect(Collectors.toList());
    }

    public LearningGoalResponse getMyGoal(Long userId) {
        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "ACTIVE")
                .orderByAsc(LearningGoal::getTargetDate)
                .last("limit 1"));
        return toResponse(userId, goal);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_STUDENT_DASHBOARD, key = "#userId")
    public LearningGoalResponse upsertMyGoal(Long userId, LearningGoalUpsertRequest request) {
        synchronized (userLocks.computeIfAbsent(userId, key -> new Object())) {
            try {
                return doUpsertMyGoal(userId, request);
            } finally {
                userLocks.remove(userId);
            }
        }
    }

    private LearningGoalResponse doUpsertMyGoal(Long userId, LearningGoalUpsertRequest request) {
        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "ACTIVE")
                .orderByAsc(LearningGoal::getTargetDate)
                .last("limit 1"));
        if (goal == null) {
            goal = new LearningGoal();
            goal.setUserId(userId);
            goal.setStatus("ACTIVE");
            applyScoreGoal(goal, request);
            // 兼容旧字段：无新目标字段时退化为旧周目标
            if (goal.getSubjectId() == null) {
                goal.setWeeklyExerciseTarget(defaultIfNull(request.getWeeklyExerciseTarget(), 10));
                goal.setWeeklyStudyMinutesTarget(defaultIfNull(request.getWeeklyStudyMinutesTarget(), 300));
                goal.setNote(request.getNote());
            }
            learningGoalMapper.insert(goal);
        } else {
            applyScoreGoal(goal, request);
            if (request.getWeeklyExerciseTarget() != null) {
                goal.setWeeklyExerciseTarget(request.getWeeklyExerciseTarget());
            }
            if (request.getWeeklyStudyMinutesTarget() != null) {
                goal.setWeeklyStudyMinutesTarget(request.getWeeklyStudyMinutesTarget());
            }
            if (request.getNote() != null) {
                goal.setNote(request.getNote());
            }
            learningGoalMapper.updateById(goal);
        }
        return toResponse(userId, goal);
    }

    /** 归档目标（用户自己标记完成/放弃） */
    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_STUDENT_DASHBOARD, key = "#userId")
    public void archiveGoal(Long userId, Long goalId, String status) {
        LearningGoal goal = learningGoalMapper.selectById(goalId);
        if (goal == null || !userId.equals(goal.getUserId())) {
            throw new BusinessException(404, "目标不存在");
        }
        goal.setStatus(status);
        learningGoalMapper.updateById(goal);
    }

    private void applyScoreGoal(LearningGoal goal, LearningGoalUpsertRequest request) {
        if (request.getSubjectId() != null) {
            goal.setSubjectId(request.getSubjectId());
        }
        if (request.getTitle() != null) {
            goal.setTitle(request.getTitle());
        }
        if (request.getTargetScore() != null) {
            goal.setTargetScore(request.getTargetScore());
        }
        if (request.getDailyMinutes() != null) {
            goal.setDailyMinutes(request.getDailyMinutes());
        }
        if (request.getStartDate() != null) {
            goal.setStartDate(request.getStartDate());
        }
        if (request.getTargetDate() != null) {
            goal.setTargetDate(request.getTargetDate());
        }
    }

    private LearningGoalResponse toResponse(Long userId, LearningGoal goal) {
        LearningGoalResponse response = new LearningGoalResponse();
        if (goal == null) {
            return response;  // 空响应：无目标
        }
        response.setId(goal.getId());
        response.setSubjectId(goal.getSubjectId());
        response.setTitle(goal.getTitle());
        response.setTargetScore(goal.getTargetScore());
        response.setDailyMinutes(goal.getDailyMinutes());
        response.setStartDate(goal.getStartDate());
        response.setTargetDate(goal.getTargetDate());
        response.setStatus(goal.getStatus());
        response.setWeeklyExerciseTarget(defaultIfNull(goal.getWeeklyExerciseTarget(), 10));
        response.setWeeklyStudyMinutesTarget(defaultIfNull(goal.getWeeklyStudyMinutesTarget(), 300));
        response.setNote(goal.getNote());

        // 分数预估 + 差距 + 剩余天数
        BigDecimal estimated = estimateScore(goal);
        response.setEstimatedScore(estimated);
        if (goal.getTargetScore() != null && estimated != null) {
            response.setGap(goal.getTargetScore() - estimated.doubleValue());
        }
        if (goal.getTargetDate() != null) {
            response.setRemainingDays(Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), goal.getTargetDate())));
        }

        // 旧周目标进度（兼容保留）
        LocalDate today = LocalDate.now();
        LocalDate weekStartDate = today.with(DayOfWeek.MONDAY);
        LocalDate weekEndDate = weekStartDate.plusDays(6);
        LocalDateTime start = weekStartDate.atStartOfDay();
        LocalDateTime end = weekEndDate.atTime(LocalTime.MAX);
        int currentExerciseCount = (int) exerciseRecordMapper.countDistinctPapersByUserIdAndDateRange(userId, start, end);
        int currentStudyMinutes = (int) studyRecordMapper.sumDurationMinutesByUserIdAndDateRange(userId, start, end);
        response.setCurrentExerciseCount(currentExerciseCount);
        response.setCurrentStudyMinutes(currentStudyMinutes);
        response.setExerciseProgressPercent(calcPercent(currentExerciseCount, response.getWeeklyExerciseTarget()));
        response.setStudyMinutesProgressPercent(calcPercent(currentStudyMinutes, response.getWeeklyStudyMinutesTarget()));
        return response;
    }

    /**
     * 预估分 = Σ(examWeight × mastery) / Σ(examWeight) × 100。
     * 口径：分母只统计该学科下已产生练习数据、且匹配到 knowledge_point 的知识点，
     * 反映"已练考点上的加权表现"，避免无数据考点按 0 计入导致预估分系统性偏低。
     */
    private BigDecimal estimateScore(LearningGoal goal) {
        if (goal.getSubjectId() == null) {
            return null;
        }
        List<KnowledgePoint> kps = knowledgePointMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, goal.getSubjectId())
                .eq(KnowledgePoint::getEnabled, 1));
        if (kps.isEmpty()) {
            return null;
        }
        // kpId -> examWeight（默认 1.00）
        Map<Long, BigDecimal> weightMap = kps.stream().collect(Collectors.toMap(
                KnowledgePoint::getId,
                kp -> kp.getExamWeight() == null ? BigDecimal.ONE : kp.getExamWeight()));

        // 掌握度：只取已规范化为 kp_id 且属于当前学科的数据
        List<TopicMastery> masteries = masteryService.computeMastery(goal.getUserId(), goal.getSubjectId()).stream()
                .filter(m -> m.getKnowledgePointId() != null)
                .toList();

        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal weightSum = BigDecimal.ZERO;
        for (TopicMastery m : masteries) {
            BigDecimal weight = weightMap.get(m.getKnowledgePointId());
            if (weight == null) {
                continue;  // 该 kp 已被删除或非当前学科
            }
            weightSum = weightSum.add(weight);
            weightedSum = weightedSum.add(weight.multiply(BigDecimal.valueOf(m.getMasteryScore() == null ? 0 : m.getMasteryScore())));
        }
        if (weightSum.signum() <= 0) {
            return null;
        }
        return weightedSum.divide(weightSum, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    private int calcPercent(int current, Integer target) {
        int t = defaultIfNull(target, 0);
        if (t <= 0) return 0;
        return Math.min(100, (int) Math.round(current * 100.0 / t));
    }

    private int defaultIfNull(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }
}
