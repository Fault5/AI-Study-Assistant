package com.example.aistudyassistant.modules.plan.event;

/**
 * 练习提交完成事件：由 ExerciseService 发布，PlanProgressListener 订阅，
 * 用于把一次真实作答回写到每日计划的对应明细项。
 *
 * @param userId       提交者
 * @param planItemId   本次提交对应的每日计划明细项 id；自由练习路径为 null
 * @param paperId      本次提交的练习批次 id（paper_id）
 * @param knowledgePointId 本次练习对应的知识点 id，可为 null
 * @param totalCount   总题数
 * @param correctCount 答对题数
 * @param durationSeconds 总耗时（秒），可为 null
 */
public record ExerciseSubmittedEvent(Long userId, Long planItemId, Long paperId,
                                     Long knowledgePointId, int totalCount, int correctCount,
                                     Integer durationSeconds) {
}
