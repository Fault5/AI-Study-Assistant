package com.example.aistudyassistant.modules.plan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.goal.entity.LearningGoal;
import com.example.aistudyassistant.modules.goal.mapper.LearningGoalMapper;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.mapper.KnowledgePointMapper;
import com.example.aistudyassistant.modules.knowledge.service.KnowledgePointService;
import com.example.aistudyassistant.modules.mastery.dto.TopicMastery;
import com.example.aistudyassistant.modules.mastery.service.KnowledgeMasteryService;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanItemResponse;
import com.example.aistudyassistant.modules.plan.dto.DailyPlanResponse;
import com.example.aistudyassistant.modules.plan.entity.DailyPlan;
import com.example.aistudyassistant.modules.plan.entity.DailyPlanItem;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanItemMapper;
import com.example.aistudyassistant.modules.plan.mapper.DailyPlanMapper;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 每日任务生成引擎：规则决定"学什么、学多少"，AI（可选）只负责"怎么讲、怎么排"。
 *
 * <p>候选池构建与收益排序是"AI 主导"的核心：
 * <ul>
 *   <li>到期复习（REVIEW）：到期未掌握错题按知识点聚合，优先级最高，必须排；</li>
 *   <li>待巩固（EXERCISE）：已练但掌握度不足的知识点，按
 *       {@code priority = examWeight × (1 − mastery)} 排序——权重高、掌握差、越该练；</li>
 *   <li>待新学（NEW_LEARN）：完全没练过的知识点，按权重排序，最多排 1 条避免一次摊太多。</li>
 * </ul>
 * 复习占比不超过 {@value #MAX_REVIEW_RATIO}，保证每天都有新进展。
 */
@Service
public class DailyPlanGenerator {

    private static final Logger log = LoggerFactory.getLogger(DailyPlanGenerator.class);
    private static final double MAX_REVIEW_RATIO = 0.4;
    private static final int DEFAULT_DAILY_MINUTES = 60;
    private static final int CONSOLIDATE_MINUTES = 15;
    private static final int CONSOLIDATE_COUNT = 5;
    private static final int NEW_LEARN_MINUTES = 15;
    private static final int MAX_NEW_LEARN = 1;
    /** 掌握度高于此值视为"已够"，不再推巩固 */
    private static final double MASTERY_OK = 0.7;

    private final LearningGoalMapper learningGoalMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final KnowledgePointService knowledgePointService;
    private final KnowledgeMasteryService masteryService;
    private final DailyPlanMapper dailyPlanMapper;
    private final DailyPlanItemMapper dailyPlanItemMapper;
    private final PlanAdjustPolicy planAdjustPolicy;

    public DailyPlanGenerator(LearningGoalMapper learningGoalMapper,
                              WrongQuestionMapper wrongQuestionMapper,
                              KnowledgePointMapper knowledgePointMapper,
                              KnowledgePointService knowledgePointService,
                              KnowledgeMasteryService masteryService,
                              DailyPlanMapper dailyPlanMapper,
                              DailyPlanItemMapper dailyPlanItemMapper,
                              PlanAdjustPolicy planAdjustPolicy) {
        this.learningGoalMapper = learningGoalMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.knowledgePointMapper = knowledgePointMapper;
        this.knowledgePointService = knowledgePointService;
        this.masteryService = masteryService;
        this.dailyPlanMapper = dailyPlanMapper;
        this.dailyPlanItemMapper = dailyPlanItemMapper;
        this.planAdjustPolicy = planAdjustPolicy;
    }

    /**
     * 生成某用户某天的计划并落库。当天已有计划则直接返回已有（幂等）。
     *
     * @throws BusinessException 无 ACTIVE 目标时抛出（没有目标无从规划）
     */
    @Transactional
    public DailyPlanResponse generate(Long userId, LocalDate date) {
        DailyPlan existing = dailyPlanMapper.selectOne(new LambdaQueryWrapper<DailyPlan>()
                .eq(DailyPlan::getUserId, userId)
                .eq(DailyPlan::getPlanDate, date)
                .last("LIMIT 1"));
        if (existing != null) {
            return toResponse(existing, listItems(existing.getId()));
        }

        LearningGoal goal = learningGoalMapper.selectOne(new LambdaQueryWrapper<LearningGoal>()
                .eq(LearningGoal::getUserId, userId)
                .eq(LearningGoal::getStatus, "ACTIVE")
                .isNotNull(LearningGoal::getSubjectId)
                .orderByAsc(LearningGoal::getTargetDate)
                .last("LIMIT 1"));
        if (goal == null) {
            throw new BusinessException(400, "尚未设置学习目标，无法生成今日计划");
        }

        // 动态调整策略：按最近完成率自动加减载，原因写入 adjust_reason（用户可见、可解释）。
        // 先调整再读取预算，保证今天按调整后的时长排任务
        String adjustReason = planAdjustPolicy.adjustDailyBudget(userId);

        int budget = goal.getDailyMinutes() != null && goal.getDailyMinutes() > 0
                ? goal.getDailyMinutes() : DEFAULT_DAILY_MINUTES;

        ensureKnowledgePoints(goal.getSubjectId());

        List<DailyPlanItem> items = buildItems(userId, goal.getSubjectId(), budget);

        DailyPlan plan = new DailyPlan();
        plan.setUserId(userId);
        plan.setGoalId(goal.getId());
        plan.setPlanDate(date);
        plan.setPlannedMinutes(items.stream().mapToInt(DailyPlanItem::getTargetMinutes).sum());
        plan.setActualMinutes(0);
        plan.setCompletionRate(BigDecimal.ZERO);
        plan.setStatus("PENDING");
        plan.setGeneratedBy("SYSTEM");
        plan.setAdjustReason(adjustReason);
        dailyPlanMapper.insert(plan);

        for (DailyPlanItem item : items) {
            item.setPlanId(plan.getId());
            item.setUserId(userId);
            dailyPlanItemMapper.insert(item);
        }

        log.info("已生成用户 {} 的 {} 日计划：{} 项，共 {} 分钟", userId, date, items.size(), plan.getPlannedMinutes());
        return toResponse(plan, items);
    }

    /**
     * 目标科目没有任何知识点时，自动调用 AI 生成一批并入库，避免"今天没有安排任务"。
     * AI 失败不阻塞主流程：本次按空计划处理，下次进入页面时会再次尝试补齐。
     */
    private void ensureKnowledgePoints(Long subjectId) {
        Long count = knowledgePointMapper.selectCount(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, subjectId)
                .eq(KnowledgePoint::getEnabled, 1));
        if (count != null && count > 0) {
            return;
        }
        try {
            knowledgePointService.generateWithAi(subjectId);
        } catch (Exception e) {
            log.warn("AI 自动生成知识点失败，本次按空计划处理: {}", e.getMessage());
        }
    }

    /**
     * 纯规则：根据目标科目与预算，构建当天任务项列表（不落库，便于单测）。
     */
    List<DailyPlanItem> buildItems(Long userId, Long subjectId, int budget) {
        List<DailyPlanItem> items = new ArrayList<>();
        int used = 0;

        // 1. 到期复习：按知识点聚合到期错题，优先级最高
        List<WrongQuestion> due = wrongQuestionMapper.selectList(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .eq(WrongQuestion::getSubjectId, subjectId)
                .eq(WrongQuestion::getMastered, 0)
                .isNotNull(WrongQuestion::getNextReviewDate)
                .le(WrongQuestion::getNextReviewDate, LocalDate.now()));
        Map<Long, List<WrongQuestion>> byKp = due.stream()
                .filter(wq -> wq.getKnowledgePointId() != null)
                .collect(Collectors.groupingBy(WrongQuestion::getKnowledgePointId, LinkedHashMap::new, Collectors.toList()));
        int reviewBudget = (int) (budget * MAX_REVIEW_RATIO);
        for (Map.Entry<Long, List<WrongQuestion>> entry : byKp.entrySet()) {
            if (used >= reviewBudget) {
                break;
            }
            int count = entry.getValue().size();
            int minutes = Math.min(Math.max(count * 2, 10), 20);  // 每题约2分钟，上下限10~20分钟
            minutes = Math.min(minutes, reviewBudget - used);
            if (minutes <= 0) {
                continue;
            }
            DailyPlanItem item = item(0, "REVIEW", subjectId, entry.getKey(),
                    "复习到期错题", "巩固 " + count + " 道到期错题", count, minutes, "中等");
            items.add(item);
            used += minutes;
        }

        // 2. 待巩固：已练但掌握度不足的知识点，按 examWeight × (1−mastery) 降序
        Map<Long, TopicMastery> masteryByKp = masteryService.computeMastery(userId, subjectId).stream()
                .filter(m -> m.getKnowledgePointId() != null)
                .collect(Collectors.toMap(TopicMastery::getKnowledgePointId, m -> m));
        List<KnowledgePoint> kps = knowledgePointMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, subjectId)
                .eq(KnowledgePoint::getEnabled, 1));

        List<KnowledgePoint> consolidate = new ArrayList<>();
        List<KnowledgePoint> newLearn = new ArrayList<>();
        for (KnowledgePoint kp : kps) {
            TopicMastery m = masteryByKp.get(kp.getId());
            if (m == null) {
                newLearn.add(kp);
            } else if (m.getMasteryScore() != null && m.getMasteryScore() < MASTERY_OK) {
                consolidate.add(kp);
            }
        }
        consolidate.sort(Comparator.comparingDouble(
                (KnowledgePoint kp) -> weight(kp) * (1 - score(kp, masteryByKp))).reversed());
        newLearn.sort(Comparator.comparingDouble(this::weight).reversed());

        for (KnowledgePoint kp : consolidate) {
            if (budget - used < CONSOLIDATE_MINUTES) {
                break;
            }
            DailyPlanItem item = item(1, "EXERCISE", subjectId, kp.getId(),
                    "巩固" + kp.getName(), "练习 5 道" + kp.getName() + "的题",
                    CONSOLIDATE_COUNT, CONSOLIDATE_MINUTES, "中等");
            items.add(item);
            used += CONSOLIDATE_MINUTES;
        }

        // 3. 待新学：完全没练过的知识点，最多 1 条
        if (budget - used >= NEW_LEARN_MINUTES && !newLearn.isEmpty()) {
            KnowledgePoint kp = newLearn.get(0);
            DailyPlanItem item = item(2, "NEW_LEARN", subjectId, kp.getId(),
                    "学习" + kp.getName(), "先学" + kp.getName() + "的基本概念",
                    5, NEW_LEARN_MINUTES, "简单");
            items.add(item);
        }

        return items;
    }

    private DailyPlanItem item(int order, String taskType, Long subjectId, Long kpId,
                               String title, String desc, Integer count, Integer minutes, String difficulty) {
        DailyPlanItem item = new DailyPlanItem();
        item.setItemOrder(order);
        item.setTaskType(taskType);
        item.setSubjectId(subjectId);
        item.setKnowledgePointId(kpId);
        item.setTitle(title);
        item.setDescription(desc);
        item.setTargetCount(count);
        item.setTargetMinutes(minutes);
        item.setDifficulty(difficulty);
        item.setStatus("PENDING");
        return item;
    }

    private double weight(KnowledgePoint kp) {
        return kp.getExamWeight() == null ? 1.0 : kp.getExamWeight().doubleValue();
    }

    private double score(KnowledgePoint kp, Map<Long, TopicMastery> masteryByKp) {
        TopicMastery m = masteryByKp.get(kp.getId());
        return m == null || m.getMasteryScore() == null ? 0 : m.getMasteryScore();
    }

    private List<DailyPlanItem> listItems(Long planId) {
        return dailyPlanItemMapper.selectList(new LambdaQueryWrapper<DailyPlanItem>()
                .eq(DailyPlanItem::getPlanId, planId)
                .orderByAsc(DailyPlanItem::getItemOrder));
    }

    private DailyPlanResponse toResponse(DailyPlan plan, List<DailyPlanItem> items) {
        DailyPlanResponse response = new DailyPlanResponse();
        response.setId(plan.getId());
        response.setGoalId(plan.getGoalId());
        response.setPlanDate(plan.getPlanDate());
        response.setPlannedMinutes(plan.getPlannedMinutes());
        response.setActualMinutes(plan.getActualMinutes());
        response.setCompletionRate(plan.getCompletionRate());
        response.setStatus(plan.getStatus());
        response.setSummary(plan.getSummary());
        response.setAdjustReason(plan.getAdjustReason());
        response.setItems(items.stream().map(this::toItemResponse).toList());
        return response;
    }

    private DailyPlanItemResponse toItemResponse(DailyPlanItem item) {
        DailyPlanItemResponse response = new DailyPlanItemResponse();
        response.setId(item.getId());
        response.setItemOrder(item.getItemOrder());
        response.setTaskType(item.getTaskType());
        response.setSubjectId(item.getSubjectId());
        response.setKnowledgePointId(item.getKnowledgePointId());
        response.setTitle(item.getTitle());
        response.setDescription(item.getDescription());
        response.setTargetCount(item.getTargetCount());
        response.setTargetMinutes(item.getTargetMinutes());
        response.setDifficulty(item.getDifficulty());
        response.setStatus(item.getStatus());
        response.setBizId(item.getBizId());
        response.setActualCount(item.getActualCount());
        response.setActualCorrect(item.getActualCorrect());
        response.setActualMinutes(item.getActualMinutes());
        response.setMasteryDelta(item.getMasteryDelta());
        return response;
    }
}
