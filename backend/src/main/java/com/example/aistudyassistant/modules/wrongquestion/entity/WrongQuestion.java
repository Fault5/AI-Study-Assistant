package com.example.aistudyassistant.modules.wrongquestion.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("wrong_question")
public class WrongQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long subjectId;
    private String subjectName;
    private String questionType;
    private String stemMd5;
    private String questionStem;
    private String userAnswer;
    private String correctAnswer;
    private String analysis;
    private Integer mastered;
    private Integer wrongCount;
    private Integer reviewCount;
    private LocalDate nextReviewDate;
    private Long sourceExerciseId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
