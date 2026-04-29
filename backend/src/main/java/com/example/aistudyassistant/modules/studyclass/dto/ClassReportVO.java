package com.example.aistudyassistant.modules.studyclass.dto;

import lombok.Data;

@Data
public class ClassReportVO {
    private Long id;
    private String reportType;
    private String startDate;
    private String endDate;
    private Object content;
    private String createdAt;
}
