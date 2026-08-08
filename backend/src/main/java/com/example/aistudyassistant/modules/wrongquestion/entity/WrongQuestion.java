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
    /** 原题所属知识点文本，用于错题重做时回填到 exercise_record 的 topic。 */
    private String topic;
    /** 原题难度文本，用于错题重做时回填到 exercise_record 的 difficulty。 */
    private String difficulty;
    /** 对应 knowledge_point.id，为空表示尚未完成知识点规范化。 */
    private Long knowledgePointId;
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
