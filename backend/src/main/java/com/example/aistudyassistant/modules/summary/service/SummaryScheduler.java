package com.example.aistudyassistant.modules.summary.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class SummaryScheduler {

    private static final Logger log = LoggerFactory.getLogger(SummaryScheduler.class);

    private final SummaryService summaryService;
    private final StudyRecordMapper studyRecordMapper;

    public SummaryScheduler(SummaryService summaryService, StudyRecordMapper studyRecordMapper) {
        this.summaryService = summaryService;
        this.studyRecordMapper = studyRecordMapper;
    }

    @Scheduled(cron = "0 50 23 * * ?")
    public void dailyTask() {
        LocalDate today = LocalDate.now();
        List<Long> userIds = getActiveUserIds(today.atStartOfDay(), today.atTime(LocalTime.MAX));
        log.info("[定时任务] 日报生成，活跃用户数: {}", userIds.size());
        for (Long userId : userIds) {
            try {
                summaryService.generateAuto(userId, "DAY");
            } catch (Exception e) {
                log.error("[定时任务] 日报生成失败 userId={}", userId, e);
            }
        }
    }

    @Scheduled(cron = "0 50 23 ? * SUN")
    public void weeklyTask() {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        List<Long> userIds = getActiveUserIds(weekStart.atStartOfDay(), today.atTime(LocalTime.MAX));
        log.info("[定时任务] 周报生成，活跃用户数: {}", userIds.size());
        for (Long userId : userIds) {
            try {
                summaryService.generateAuto(userId, "WEEK");
            } catch (Exception e) {
                log.error("[定时任务] 周报生成失败 userId={}", userId, e);
            }
        }
    }

    @Scheduled(cron = "0 50 23 L * ?")
    public void monthlyTask() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.minusDays(29);
        List<Long> userIds = getActiveUserIds(monthStart.atStartOfDay(), today.atTime(LocalTime.MAX));
        log.info("[定时任务] 月报生成，活跃用户数: {}", userIds.size());
        for (Long userId : userIds) {
            try {
                summaryService.generateAuto(userId, "MONTH");
            } catch (Exception e) {
                log.error("[定时任务] 月报生成失败 userId={}", userId, e);
            }
        }
    }

    private List<Long> getActiveUserIds(LocalDateTime start, LocalDateTime end) {
        return studyRecordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                        .in(StudyRecord::getBizType, "QA_CHAT", "EXERCISE_PRACTICE")
                        .ge(StudyRecord::getCreateTime, start)
                        .le(StudyRecord::getCreateTime, end)
                        .select(StudyRecord::getUserId))
                .stream()
                .map(StudyRecord::getUserId)
                .distinct()
                .collect(Collectors.toList());
    }
}
