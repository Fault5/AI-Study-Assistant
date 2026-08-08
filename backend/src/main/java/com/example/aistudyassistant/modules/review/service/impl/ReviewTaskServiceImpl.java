package com.example.aistudyassistant.modules.review.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.message.service.MessageService;
import com.example.aistudyassistant.modules.review.entity.ReviewTask;
import com.example.aistudyassistant.modules.review.mapper.ReviewTaskMapper;
import com.example.aistudyassistant.modules.review.service.ReviewTaskService;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionResponse;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.example.aistudyassistant.modules.email.service.EmailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReviewTaskServiceImpl implements ReviewTaskService {

    private final ReviewTaskMapper reviewTaskMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final MessageService messageService;
    private final EmailService emailService;
    private final SysUserMapper sysUserMapper;

    public ReviewTaskServiceImpl(ReviewTaskMapper reviewTaskMapper,
                                 WrongQuestionMapper wrongQuestionMapper,
                                 ExerciseRecordMapper exerciseRecordMapper,
                                 MessageService messageService,
                                 EmailService emailService,
                                 SysUserMapper sysUserMapper) {
        this.reviewTaskMapper = reviewTaskMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.messageService = messageService;
        this.emailService = emailService;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public List<WrongQuestionResponse> getDueReviewTasks(Long userId) {
        List<ReviewTask> tasks = reviewTaskMapper.selectList(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getUserId, userId)
                        .eq(ReviewTask::getReminded, 0)
                        .le(ReviewTask::getScheduledAt, LocalDateTime.now()));

        if (tasks.isEmpty()) {
            return List.of();
        }

        List<Long> wqIds = tasks.stream().map(ReviewTask::getWrongQuestionId).toList();
        List<WrongQuestion> wrongQuestions = wrongQuestionMapper.selectList(
                new LambdaQueryWrapper<WrongQuestion>()
                        .in(WrongQuestion::getId, wqIds)
                        .eq(WrongQuestion::getUserId, userId)
                        // 已掌握的错题不再需要复习：任务生成后用户可能通过其他入口标记掌握
                        .eq(WrongQuestion::getMastered, 0));

        Map<Long, ExerciseRecord> exerciseRecordMap = buildExerciseRecordMap(wrongQuestions);

        return wrongQuestions.stream()
                .map(wq -> toResponse(wq, exerciseRecordMap))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void generateReviewTasks(Long userId) {
        List<WrongQuestion> dueQuestions = wrongQuestionMapper.selectList(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0)
                        .isNotNull(WrongQuestion::getNextReviewDate)
                        .le(WrongQuestion::getNextReviewDate, LocalDate.now()));

        for (WrongQuestion wq : dueQuestions) {
            // 去重维度必须是"这道错题的这个复习日期"，不能只看 reminded=0：
            // 否则昨天的任务在 8 点被标记 reminded=1 后，今天 0 点会再插一条，
            // 每天累积一条，最终同一道错题堆出上百条重复任务。
            // nextReviewDate 只在用户重做后才推进，因此按它去重恰好等价于"每个复习周期一条任务"。
            Long existingCount = reviewTaskMapper.selectCount(
                    new LambdaQueryWrapper<ReviewTask>()
                            .eq(ReviewTask::getUserId, userId)
                            .eq(ReviewTask::getWrongQuestionId, wq.getId())
                            .eq(ReviewTask::getScheduledAt, wq.getNextReviewDate().atStartOfDay()));

            if (existingCount == null || existingCount == 0) {
                ReviewTask task = new ReviewTask();
                task.setUserId(userId);
                task.setWrongQuestionId(wq.getId());
                task.setScheduledAt(wq.getNextReviewDate().atStartOfDay());
                task.setReminded(0);
                task.setCreateTime(LocalDateTime.now());
                reviewTaskMapper.insert(task);
            }
        }
    }

    @Override
    @Transactional
    public void sendReviewReminders() {
        LocalDateTime now = LocalDateTime.now();

        List<ReviewTask> dueTasks = reviewTaskMapper.selectList(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getReminded, 0)
                        .le(ReviewTask::getScheduledAt, now));

        for (ReviewTask task : dueTasks) {
            WrongQuestion wq = wrongQuestionMapper.selectById(task.getWrongQuestionId());
            if (wq == null || !wq.getUserId().equals(task.getUserId())) {
                continue;
            }
            if (wq.getMastered() != null && wq.getMastered() == 1) {
                // 已掌握的错题无需提醒；标记已提醒，避免每轮重复扫描
                task.setReminded(1);
                task.setRemindedAt(now);
                reviewTaskMapper.updateById(task);
                continue;
            }

            String title = "复习提醒";
            String content = String.format("您有一道%s科目的错题需要复习：%s",
                    wq.getSubjectName() != null ? wq.getSubjectName() : "未知",
                    wq.getQuestionStem().length() > 50
                            ? wq.getQuestionStem().substring(0, 50) + "..."
                            : wq.getQuestionStem());

            messageService.send(task.getUserId(), "REVIEW", title, content, wq.getId(), "WRONG_QUESTION");

            SysUser user = sysUserMapper.selectById(task.getUserId());
            if (user != null && StringUtils.hasText(user.getEmail())) {
                try {
                    emailService.sendReminderEmail(user.getEmail(), title, content);
                } catch (Exception e) {
                    // 邮件发送失败不影响流程
                }
            }

            task.setReminded(1);
            task.setRemindedAt(now);
            reviewTaskMapper.updateById(task);
        }
    }

    private Map<Long, ExerciseRecord> buildExerciseRecordMap(List<WrongQuestion> wrongQuestions) {
        List<Long> exerciseIds = wrongQuestions.stream()
                .map(WrongQuestion::getSourceExerciseId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        if (exerciseIds.isEmpty()) {
            return Map.of();
        }

        return exerciseRecordMapper.selectBatchIds(exerciseIds).stream()
                .collect(Collectors.toMap(ExerciseRecord::getId, er -> er));
    }

    private WrongQuestionResponse toResponse(WrongQuestion item, Map<Long, ExerciseRecord> exerciseRecordMap) {
        ExerciseRecord er = item.getSourceExerciseId() != null
                ? exerciseRecordMap.get(item.getSourceExerciseId()) : null;
        String optionsJson = er != null ? er.getOptionsJson() : null;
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

    private List<com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse> parseOptionsJson(String optionsJson) {
        if (!StringUtils.hasText(optionsJson)) {
            return null;
        }
        try {
            com.fasterxml.jackson.core.type.TypeReference<List<com.example.aistudyassistant.modules.exercise.dto.ExerciseOptionResponse>> typeRef =
                    new com.fasterxml.jackson.core.type.TypeReference<>() {};
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(optionsJson, typeRef);
        } catch (Exception e) {
            return null;
        }
    }
}
