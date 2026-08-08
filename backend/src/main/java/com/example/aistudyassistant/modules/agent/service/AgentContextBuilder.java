package com.example.aistudyassistant.modules.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 构建 Agent 决策所需的用户学习上下文。
 * 在 Agent 开始 ReAct 循环前，预先注入关键数据摘要，减少工具调用次数。
 * 每次查询独立 try-catch，确保单次失败不阻断整个 Agent 流程。
 */
@Component
public class AgentContextBuilder {

    private static final Logger log = LoggerFactory.getLogger(AgentContextBuilder.class);

    private final StudyRecordMapper studyRecordMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final LearningGoalMapper learningGoalMapper;

    public AgentContextBuilder(StudyRecordMapper studyRecordMapper,
                               WrongQuestionMapper wrongQuestionMapper,
                               LearningGoalMapper learningGoalMapper) {
        this.studyRecordMapper = studyRecordMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.learningGoalMapper = learningGoalMapper;
    }

    public String buildContext(Long userId) {
        StringBuilder sb = new StringBuilder();

        // 最近 7 天学习记录
        long recentRecordCount = safeCount(() -> {
            LocalDateTime weekAgo = LocalDate.now().minusDays(7).atStartOfDay();
            return studyRecordMapper.selectCount(
                    new LambdaQueryWrapper<StudyRecord>()
                            .eq(StudyRecord::getUserId, userId)
                            .ge(StudyRecord::getCreateTime, weekAgo));
        }, "studyRecord");
        sb.append("最近7天学习记录：").append(recentRecordCount).append("条\n");

        // 未掌握错题数
        long unmasteredCount = safeCount(() -> wrongQuestionMapper.selectCount(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0)), "unmasteredWrongQuestion");
        sb.append("未掌握错题：").append(unmasteredCount).append("道\n");

        // 今日待复习数
        long dueTodayCount = safeCount(() -> wrongQuestionMapper.selectCount(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getMastered, 0)
                        .isNotNull(WrongQuestion::getNextReviewDate)
                        .le(WrongQuestion::getNextReviewDate, LocalDate.now())), "dueTodayWrongQuestion");
        sb.append("今日待复习：").append(dueTodayCount).append("道\n");

        // 学习目标数
        long goalCount = safeCount(() -> learningGoalMapper.selectCount(
                new LambdaQueryWrapper<LearningGoal>()
                        .eq(LearningGoal::getUserId, userId)), "learningGoal");
        sb.append("学习目标数：").append(goalCount).append("个\n");

        return sb.toString();
    }

    /**
     * 安全执行 count 查询，失败时返回 0 并记录警告
     */
    private long safeCount(java.util.function.Supplier<Long> supplier, String queryName) {
        try {
            Long result = supplier.get();
            return result != null ? result : 0L;
        } catch (Exception e) {
            log.warn("AgentContextBuilder 查询 {} 失败: {}", queryName, e.getMessage());
            return 0L;
        }
    }
}
