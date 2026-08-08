package com.example.aistudyassistant.modules.studyrecord.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.config.CacheConfig;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import com.example.aistudyassistant.modules.points.service.PointsService;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionEndRequest;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionResponse;
import com.example.aistudyassistant.modules.studyrecord.dto.StudySessionStartRequest;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.entity.StudySession;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudySessionMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class StudyRecordService {

    public static final String DAILY_LOGIN_BIZ_TYPE = "DAILY_LOGIN";

    private final StudyRecordMapper studyRecordMapper;
    private final StudySessionMapper studySessionMapper;
    private final PointsService pointsService;
    private final AchievementService achievementService;

    public StudyRecordService(StudyRecordMapper studyRecordMapper,
                              StudySessionMapper studySessionMapper,
                              PointsService pointsService,
                              AchievementService achievementService) {
        this.studyRecordMapper = studyRecordMapper;
        this.studySessionMapper = studySessionMapper;
        this.pointsService = pointsService;
        this.achievementService = achievementService;
    }

    public void save(StudyRecord record) {
        studyRecordMapper.insert(record);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.CACHE_STUDENT_DASHBOARD, key = "#userId")
    public CheckInResult checkIn(Long userId) {
        LocalDate today = LocalDate.now();
        StudyRecord existingToday = findDailyLoginRecord(userId, today);
        if (existingToday != null) {
            int streakDays = calculateConsecutiveDays(userId);
            return new CheckInResult(true, streakDays, false, "今日已打卡，连续 " + streakDays + " 天");
        }

        boolean firstCheckInToday = false;
        try {
            StudyRecord checkInRecord = new StudyRecord();
            checkInRecord.setUserId(userId);
            checkInRecord.setBizType(DAILY_LOGIN_BIZ_TYPE);
            checkInRecord.setBizDate(today);
            checkInRecord.setActionDesc("每日打卡");
            checkInRecord.setCreateTime(LocalDateTime.now());
            studyRecordMapper.insert(checkInRecord);
            firstCheckInToday = true;
        } catch (DuplicateKeyException ignored) {
            // 并发下已有请求完成今日打卡，按幂等成功处理
        }

        int streakDays = calculateConsecutiveDays(userId);
        if (firstCheckInToday) {
            pointsService.addPoints(userId, 5, DAILY_LOGIN_BIZ_TYPE, null, "每日打卡奖励");
            achievementService.checkDailyLoginAchievements(userId, streakDays);
            return new CheckInResult(true, streakDays, true, "打卡成功！连续 " + streakDays + " 天");
        }
        return new CheckInResult(true, streakDays, false, "今日已打卡，连续 " + streakDays + " 天");
    }

    public boolean hasCheckedInOnDate(Long userId, LocalDate date) {
        return findDailyLoginRecord(userId, date) != null;
    }

    public StudyRecord findDailyLoginRecord(Long userId, LocalDate date) {
        return studyRecordMapper.selectOne(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getUserId, userId)
                        .eq(StudyRecord::getBizType, DAILY_LOGIN_BIZ_TYPE)
                        .eq(StudyRecord::getBizDate, date)
                        .last("LIMIT 1"));
    }

    /**
     * 计算连续打卡天数
     */
    public int calculateConsecutiveDays(Long userId) {
        List<StudyRecord> records = studyRecordMapper.selectList(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getUserId, userId)
                        .eq(StudyRecord::getBizType, DAILY_LOGIN_BIZ_TYPE)
                        .orderByDesc(StudyRecord::getBizDate)
                        .orderByDesc(StudyRecord::getCreateTime));

        if (records.isEmpty()) {
            return 0;
        }

        Set<LocalDate> dates = new HashSet<>();
        for (StudyRecord record : records) {
            if (record.getBizDate() != null) {
                dates.add(record.getBizDate());
            } else if (record.getCreateTime() != null) {
                dates.add(record.getCreateTime().toLocalDate());
            }
        }

        if (dates.isEmpty()) {
            return 0;
        }

        List<LocalDate> sortedDates = dates.stream()
                .sorted(LocalDate::compareTo)
                .toList()
                .reversed();

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate lastCheckIn = sortedDates.get(0);
        if (!lastCheckIn.equals(today) && !lastCheckIn.equals(yesterday)) {
            return 0;
        }

        int streak = 1;
        for (int i = 1; i < sortedDates.size(); i++) {
            if (sortedDates.get(i).equals(sortedDates.get(i - 1).minusDays(1))) {
                streak++;
            } else {
                break;
            }
        }

        return streak;
    }

    public StudySessionResponse startSession(Long userId, StudySessionStartRequest request) {
        StudySession session = new StudySession();
        session.setUserId(userId);
        session.setBizType(request.getBizType());
        session.setBizId(request.getBizId());
        session.setActionDesc(request.getActionDesc());
        session.setStartTime(LocalDateTime.now());
        session.setStatus(0);
        studySessionMapper.insert(session);
        return new StudySessionResponse(session.getId(), null, "学习会话已开始");
    }

    @Transactional
    public StudySessionResponse endSession(Long userId, StudySessionEndRequest request) {
        StudySession session = studySessionMapper.selectById(request.getSessionId());
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BusinessException(404, "学习会话不存在");
        }
        if (session.getStatus() != null && session.getStatus() == 1) {
            return new StudySessionResponse(session.getId(), session.getDurationMinutes(), "学习会话已结束");
        }

        LocalDateTime endTime = LocalDateTime.now();
        int durationMinutes = (int) java.time.Duration.between(session.getStartTime(), endTime).toMinutes();
        if (durationMinutes < 0) {
            durationMinutes = 0;
        }

        session.setEndTime(endTime);
        session.setDurationMinutes(durationMinutes);
        session.setStatus(1);
        studySessionMapper.updateById(session);

        StudyRecord studyRecord = new StudyRecord();
        studyRecord.setUserId(userId);
        studyRecord.setBizType(session.getBizType());
        studyRecord.setBizId(session.getBizId() == null ? session.getId() : session.getBizId());
        studyRecord.setActionDesc(session.getActionDesc());
        studyRecord.setDurationMinutes(durationMinutes);
        studyRecordMapper.insert(studyRecord);

        return new StudySessionResponse(session.getId(), durationMinutes, "学习会话已结束");
    }

    public Page<StudyRecord> listRecords(Long userId, String bizType, long current, long size) {
        Page<StudyRecord> page = new Page<>(current, size);
        LambdaQueryWrapper<StudyRecord> wrapper = new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StringUtils.hasText(bizType), StudyRecord::getBizType, bizType)
                .orderByDesc(StudyRecord::getCreateTime);
        return studyRecordMapper.selectPage(page, wrapper);
    }

    public int countExerciseRecords(Long userId) {
        Long count = studyRecordMapper.selectCount(
                new LambdaQueryWrapper<StudyRecord>()
                        .eq(StudyRecord::getUserId, userId)
                        .eq(StudyRecord::getBizType, "EXERCISE_PRACTICE"));
        return count != null ? count.intValue() : 0;
    }

    public record CheckInResult(boolean checkedInToday,
                                int streakDays,
                                boolean firstCheckInToday,
                                String message) {
    }
}
