package com.example.aistudyassistant.modules.exercise.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class ExerciseRecordExportRow {
    @ExcelProperty("学科")
    private String subjectName;
    @ExcelProperty("知识点")
    private String topic;
    @ExcelProperty("题型")
    private String questionType;
    @ExcelProperty("难度")
    private String difficulty;
    @ExcelProperty("题干")
    private String questionStem;
    @ExcelProperty("我的答案")
    private String userAnswer;
    @ExcelProperty("正确答案")
    private String correctAnswer;
    @ExcelProperty("是否正确")
    private String isCorrect;
    @ExcelProperty("得分")
    private Integer score;
}
