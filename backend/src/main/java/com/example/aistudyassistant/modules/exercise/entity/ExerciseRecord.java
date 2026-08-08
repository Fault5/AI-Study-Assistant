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
    /** 对应 knowledge_point.id，为空表示该记录创建时尚未完成知识点规范化。 */
    private Long knowledgePointId;
    /** 对应 question_bank.id，为空表示自由练习/错题重做路径未携带题库 id。 */
    private Long questionId;
    private String questionType;
    private String difficulty;
    private Integer questionIndex;
    private String questionStem;
    private String optionsJson;
    private String correctAnswer;
    private String userAnswer;
    private Integer isCorrect;
    private String analysis;
    /** 该题作答耗时（秒），供难度校准与 SM-2 质量评分；可为 null */
    private Integer elapsedSeconds;
    private Integer score;
    private String evaluationComment;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
