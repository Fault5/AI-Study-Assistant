package com.example.aistudyassistant.modules.agent.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class StudyRecordQueryTool implements AgentToolBean {

    private final StudyRecordMapper studyRecordMapper;
    private final ObjectMapper objectMapper;

    public StudyRecordQueryTool(StudyRecordMapper studyRecordMapper, ObjectMapper objectMapper) {
        this.studyRecordMapper = studyRecordMapper;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "query_study_records", description = "查询用户最近的学习记录，包括问答、练习、文档学习等。用于了解用户的学习活跃度、学科分布和学习习惯。")
    public String queryStudyRecords(
            @ToolParam(description = "最近多少天的记录，默认7", required = false) Integer days,
            @ToolParam(description = "筛选类型：QA_CHAT/EXERCISE_PRACTICE/DOCUMENT_SUMMARY/DAILY_LOGIN，不传则不筛选", required = false) String bizType,
            ToolContext toolContext) {
        Long userId = AgentToolSupport.currentUserId(toolContext);
        int effectiveDays = days != null ? days : 7;

        LocalDateTime startTime = LocalDate.now().minusDays(effectiveDays).atStartOfDay();
        LocalDateTime endTime = LocalDateTime.now();

        LambdaQueryWrapper<StudyRecord> wrapper = new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .ge(StudyRecord::getCreateTime, startTime)
                .le(StudyRecord::getCreateTime, endTime)
                .orderByDesc(StudyRecord::getCreateTime);
        if (StringUtils.hasText(bizType)) {
            wrapper.eq(StudyRecord::getBizType, bizType);
        }

        List<StudyRecord> records = studyRecordMapper.selectList(wrapper);

        Map<String, Integer> typeCount = new LinkedHashMap<>();
        for (StudyRecord record : records) {
            typeCount.merge(record.getBizType(), 1, Integer::sum);
        }

        List<Map<String, Object>> recentRecords = records.stream()
                .limit(10)
                .map(r -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("bizType", r.getBizType());
                    item.put("actionDesc", r.getActionDesc());
                    item.put("createTime", r.getCreateTime() != null ? r.getCreateTime().toString() : null);
                    item.put("durationMinutes", r.getDurationMinutes());
                    return item;
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRecords", records.size());
        result.put("days", effectiveDays);
        result.put("byType", typeCount);
        result.put("recentRecords", recentRecords);

        String resultJson = toJson(result);
        AgentToolSupport.recorder(toolContext).record("query_study_records",
                toJson(Map.of("days", effectiveDays, "bizType", String.valueOf(bizType))), resultJson);
        return resultJson;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{\"error\":\"序列化失败\"}";
        }
    }
}
