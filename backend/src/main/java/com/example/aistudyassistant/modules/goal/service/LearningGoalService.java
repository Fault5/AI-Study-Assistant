package com.example.aistudyassistant.modules.goal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalResponse;
import com.example.aistudyassistant.modules.goal.dto.LearningGoalUpsertRequest;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class LearningGoalService {

    private final LearningGoalMapper learningGoalMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final StudyRecordMapper studyRecordMapper;

    public LearningGoalService(LearningGoalMapper learningGoalMapper,
                               ExerciseRecordMapper exerciseRecordMapper,
                               StudyRecordMapper studyRecordMapper) {
        this.learningGoalMapper = learningGoalMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.studyRecordMapper = studyRecordMapper;
    }

    public LearningGoalResponse getMyGoal(Long userId) {
        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .last("limit 1"));
        return toResponse(userId, goal);
    }

    @Transactional
    public LearningGoalResponse upsertMyGoal(Long userId, LearningGoalUpsertRequest request) {
        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .last("limit 1"));
        if (goal == null) {
            goal = new LearningGoal();
            goal.setUserId(userId);
            goal.setWeeklyExerciseTarget(defaultIfNull(request.getWeeklyExerciseTarget(), 10));
            goal.setWeeklyStudyMinutesTarget(defaultIfNull(request.getWeeklyStudyMinutesTarget(), 300));
            goal.setNote(request.getNote());
            learningGoalMapper.insert(goal);
        } else {
            if (request.getWeeklyExerciseTarget() != null) {
                goal.setWeeklyExerciseTarget(request.getWeeklyExerciseTarget());
            }
            if (request.getWeeklyStudyMinutesTarget() != null) {
                goal.setWeeklyStudyMinutesTarget(request.getWeeklyStudyMinutesTarget());
            }
            goal.setNote(request.getNote());
            learningGoalMapper.updateById(goal);
        }
        return toResponse(userId, goal);
    }

    private LearningGoalResponse toResponse(Long userId, LearningGoal goal) {
        LearningGoalResponse response = new LearningGoalResponse();
        if (goal != null) {
            response.setId(goal.getId());
            response.setWeeklyExerciseTarget(defaultIfNull(goal.getWeeklyExerciseTarget(), 10));
            response.setWeeklyStudyMinutesTarget(defaultIfNull(goal.getWeeklyStudyMinutesTarget(), 300));
            response.setNote(goal.getNote());
        } else {
            response.setWeeklyExerciseTarget(10);
            response.setWeeklyStudyMinutesTarget(300);
            response.setNote(null);
        }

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

    private int calcPercent(int current, Integer target) {
        int t = defaultIfNull(target, 0);
        if (t <= 0) return 0;
        return Math.min(100, (int) Math.round(current * 100.0 / t));
    }

    private int defaultIfNull(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }
}
