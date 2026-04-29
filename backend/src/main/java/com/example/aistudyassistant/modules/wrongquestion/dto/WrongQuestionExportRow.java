package com.example.aistudyassistant.modules.wrongquestion.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class WrongQuestionExportRow {
    @ExcelProperty("学科")
    private String subjectName;
    @ExcelProperty("题型")
    private String questionType;
    @ExcelProperty("题干")
    private String questionStem;
    @ExcelProperty("我的答案")
    private String userAnswer;
    @ExcelProperty("正确答案")
    private String correctAnswer;
    @ExcelProperty("解析")
    private String analysis;
    @ExcelProperty("错误次数")
    private Integer wrongCount;
    @ExcelProperty("是否掌握")
    private String mastered;
}
