package com.example.aistudyassistant.modules.exercise.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("exercise_record")
public class ExerciseRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long paperId;
    private Long userId;
    private Long subjectId;
    private String subjectName;
    private String topic;
    private String questionType;
    private String difficulty;
    private Integer questionIndex;
    private String questionStem;
    private String optionsJson;
    private String correctAnswer;
    private String userAnswer;
    private Integer isCorrect;
    private String analysis;
    private Integer score;
    private String evaluationComment;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
