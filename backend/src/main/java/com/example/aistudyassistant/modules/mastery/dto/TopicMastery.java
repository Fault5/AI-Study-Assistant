package com.example.aistudyassistant.modules.mastery.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 某个（学科, 知识点）组合的掌握度评估结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopicMastery {

    private Long subjectId;
    private String subjectName;
    private String topic;

    /** 对应的 knowledge_point.id；null 表示该组未完成知识点规范化（按 topic 文本分组） */
    private Long knowledgePointId;

    /** 0~1 的时间衰减加权正确率，越接近 1 代表掌握越好 */
    private Double masteryScore;

    /** 计入统计的练习次数 */
    private Integer attemptCount;

    /** 练习次数是否达到判断掌握度的最低样本量；样本太少时 masteryScore 仅供参考，不宜据此下结论 */
    private Boolean confident;
}
