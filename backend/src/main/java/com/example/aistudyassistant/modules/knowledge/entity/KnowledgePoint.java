package com.example.aistudyassistant.modules.knowledge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("knowledge_point")
public class KnowledgePoint {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long subjectId;
    private String name;
    private String description;
    /**
     * 别名列表（JSON 数组字符串，如 `["HTTP协议","http","HTTP"]`），用于
     * {@code KnowledgePointService.resolveByText()} 的第二级匹配，解决 AI 出题
     * 时对同一考点用词不稳定的问题（"二叉树"/"二叉树遍历" 会被收敛到同一 KP）。
     */
    private String aliasJson;
    /**
     * 考试分值权重（默认 1.00），用于目标分数预估：
     * {@code estimatedScore = Σ(examWeight × mastery) / Σ(examWeight) × 100}。
     * 权重越大的考点，练好它对提分的贡献越大，每日任务收益排序也据此计算。
     */
    private java.math.BigDecimal examWeight;
    private Integer sortOrder;
    private Integer enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
