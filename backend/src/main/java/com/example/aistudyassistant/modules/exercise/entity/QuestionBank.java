package com.example.aistudyassistant.modules.exercise.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 题库：AI 生成的题目在此沉淀复用，避免"用完即弃"。
 * 全站作答正确率（{@code correctRate}）是校准题目真实难度的依据——
 * AI 自标的 difficulty 往往不准，全站正确率才是用户实测难度。
 */
@Data
@TableName("question_bank")
public class QuestionBank {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long subjectId;
    private Long knowledgePointId;
    private String questionType;
    private String difficulty;
    private String stem;
    private String optionsJson;
    private String correctAnswer;
    private String analysis;
    private String stemMd5;
    private String source;
    private Integer useCount;
    private BigDecimal correctRate;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
