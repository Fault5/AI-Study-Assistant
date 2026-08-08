package com.example.aistudyassistant.modules.summary.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.example.aistudyassistant.modules.summary.dto.SummaryResponse;
import com.example.aistudyassistant.modules.summary.entity.StudySummary;
import com.example.aistudyassistant.modules.summary.mapper.StudySummaryMapper;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SummaryService {

    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String QA_CHAT_BIZ_TYPE = "QA_CHAT";
    private static final String EXERCISE_PRACTICE_BIZ_TYPE = "EXERCISE_PRACTICE";
    private static final String DOCUMENT_SUMMARY_BIZ_TYPE = "DOCUMENT_SUMMARY";

    private final StudyRecordMapper studyRecordMapper;
    private final SubjectService subjectService;
    private final AiClientService aiClientService;
    private final ObjectMapper objectMapper;
    private final WrongQuestionMapper wrongQuestionMapper;
    private final StudySummaryMapper summaryMapper;

    public SummaryService(StudyRecordMapper studyRecordMapper,
                          SubjectService subjectService,
                          AiClientService aiClientService,
                          ObjectMapper objectMapper,
                          WrongQuestionMapper wrongQuestionMapper,
                          StudySummaryMapper summaryMapper) {
        this.studyRecordMapper = studyRecordMapper;
        this.subjectService = subjectService;
        this.aiClientService = aiClientService;
        this.objectMapper = objectMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
        this.summaryMapper = summaryMapper;
    }

    public void delete(Long userId, Long id) {
        StudySummary summary = summaryMapper.selectById(id);
        if (summary == null || !userId.equals(summary.getUserId())) {
            throw new BusinessException(404, "总结不存在");
        }
        summaryMapper.deleteById(id);
    }

    public SummaryResponse generate(Long userId, String periodType) {
        String normalized = normalizePeriodType(periodType);
        DateRange dateRange = resolveDateRange(normalized);

        if ("DAY".equals(normalized)) {
            StudySummary existing = summaryMapper.selectOne(new LambdaQueryWrapper<StudySummary>()
                    .eq(StudySummary::getUserId, userId)
                    .eq(StudySummary::getPeriodType, normalized)
                    .eq(StudySummary::getStartDate, dateRange.startDate())
                    .last("LIMIT 1"));
            if (existing != null) {
                return toResponse(existing);
            }
        }

        // 先生成新总结，成功后再删除旧记录，避免中途失败导致数据丢失
        SummaryResponse response = doGenerate(userId, normalized, false);

        if (!"DAY".equals(normalized)) {
            summaryMapper.delete(new LambdaQueryWrapper<StudySummary>()
                    .eq(StudySummary::getUserId, userId)
                    .eq(StudySummary::getPeriodType, normalized)
                    .eq(StudySummary::getStartDate, dateRange.startDate())
                    .ne(StudySummary::getId, response.getId()));
        }

        return response;
    }

    public List<SummaryResponse> list(Long userId, String periodType) {
        LambdaQueryWrapper<StudySummary> wrapper = new LambdaQueryWrapper<StudySummary>()
                .eq(StudySummary::getUserId, userId)
                .orderByDesc(StudySummary::getCreateTime);
        if (StringUtils.hasText(periodType)) {
            String normalized = normalizePeriodType(periodType);
            wrapper.eq(StudySummary::getPeriodType, normalized);
        }
        return summaryMapper.selectList(wrapper).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public SummaryResponse generateAuto(Long userId, String periodType) {
        String normalized = normalizePeriodType(periodType);
        DateRange dateRange = resolveDateRange(normalized);

        StudySummary existing = summaryMapper.selectOne(new LambdaQueryWrapper<StudySummary>()
                .eq(StudySummary::getUserId, userId)
                .eq(StudySummary::getPeriodType, normalized)
                .eq(StudySummary::getStartDate, dateRange.startDate())
                .last("LIMIT 1"));
        if (existing != null) {
            return toResponse(existing);
        }

        return doGenerate(userId, normalized, true);
    }

    private SummaryResponse doGenerate(Long userId, String periodType, boolean isAuto) {
        DateRange dateRange = resolveDateRange(periodType);

        List<StudyRecord> qaRecords = listStudyRecords(userId, QA_CHAT_BIZ_TYPE, dateRange);
        List<StudyRecord> exerciseRecords = listStudyRecords(userId, EXERCISE_PRACTICE_BIZ_TYPE, dateRange);
        List<StudyRecord> documentRecords = listStudyRecords(userId, DOCUMENT_SUMMARY_BIZ_TYPE, dateRange);

        Map<Long, Subject> subjectMap = subjectService.listEnabled().stream()
                .collect(Collectors.toMap(Subject::getId, item -> item));
        Map<String, Integer> topicCounter = new HashMap<>();
        Map<String, Integer> subjectFallbackCounter = new HashMap<>();
        Map<Long, SubjectStat> subjectStatMap = new HashMap<>();

        for (StudyRecord record : qaRecords) {
            accumulateSubjectStats(record, subjectMap, subjectStatMap, topicCounter, subjectFallbackCounter);
        }
        for (StudyRecord record : documentRecords) {
            accumulateSubjectStats(record, subjectMap, subjectStatMap, topicCounter, subjectFallbackCounter);
        }

        List<SummaryResponse.SubjectActivity> activities = subjectStatMap.values().stream()
                .sorted(Comparator.comparingInt(SubjectStat::activityCount).reversed()
                        .thenComparing(SubjectStat::lastActiveAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(item -> new SummaryResponse.SubjectActivity(
                        item.subjectId(),
                        item.subjectName(),
                        item.activityCount(),
                        item.documentCount(),
                        item.lastActiveAt() == null ? null : item.lastActiveAt().format(DATE_TIME_FORMATTER)
                ))
                .collect(Collectors.toList());

        List<String> focusTopics = topicCounter.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        // 若 topic 不足3个，用学科名兜底补充
        if (focusTopics.size() < 3) {
            for (Map.Entry<String, Integer> entry : subjectFallbackCounter.entrySet()) {
                if (focusTopics.size() >= 3) break;
                if (!focusTopics.contains(entry.getKey())) {
                    focusTopics.add(entry.getKey());
                }
            }
        }

        int totalQuestions = 0;
        int totalCorrect = 0;
        for (StudyRecord er : exerciseRecords) {
            Map<String, Object> meta = readMetadata(er.getMetadataJson());
            totalQuestions += asInt(meta.get("questionCount"));
            totalCorrect += asInt(meta.get("correctCount"));
            mergeTopic(topicCounter, metadataTopic(meta));
        }

        int documentSummaryCount = documentRecords.size();
        List<String> documentHighlights = documentRecords.stream()
                .map(record -> metadataTopic(readMetadata(record.getMetadataJson())))
                .filter(StringUtils::hasText)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new), ArrayList::new))
                .stream()
                .limit(3)
                .toList();

        long newWrongCount = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>()
                .eq(WrongQuestion::getUserId, userId)
                .ge(WrongQuestion::getCreateTime, dateRange.startDateTime())
                .le(WrongQuestion::getCreateTime, dateRange.endDateTime()));

        ExerciseStat exerciseStat = new ExerciseStat(exerciseRecords.size(), totalQuestions, totalCorrect, (int) newWrongCount);

        String summaryContent = aiClientService.summarize(buildSummaryPrompt(
                periodType,
                dateRange,
                qaRecords.size(),
                activities,
                focusTopics,
                exerciseStat,
                documentSummaryCount,
                documentHighlights
        ));

        StudySummary entity = new StudySummary();
        entity.setUserId(userId);
        entity.setPeriodType(periodType);
        entity.setStartDate(dateRange.startDate());
        entity.setEndDate(dateRange.endDate());
        entity.setSummaryContent(summaryContent);
        entity.setSuggestions("继续巩固薄弱环节，保持每日练习");
        entity.setSubjectActivitiesJson(toJson(activities));
        entity.setFocusTopicsJson(toJson(focusTopics));
        entity.setExerciseSessionCount(exerciseStat.sessionCount());
        entity.setExerciseTotalQuestions(exerciseStat.totalQuestions());
        entity.setExerciseCorrectCount(exerciseStat.correctCount());
        entity.setIsAutoGenerated(isAuto ? 1 : 0);
        summaryMapper.insert(entity);

        return toResponse(entity);
    }

    private List<StudyRecord> listStudyRecords(Long userId, String bizType, DateRange dateRange) {
        return studyRecordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getBizType, bizType)
                .ge(StudyRecord::getCreateTime, dateRange.startDateTime())
                .le(StudyRecord::getCreateTime, dateRange.endDateTime())
                .orderByDesc(StudyRecord::getCreateTime));
    }

    private void accumulateSubjectStats(StudyRecord record,
                                        Map<Long, Subject> subjectMap,
                                        Map<Long, SubjectStat> subjectStatMap,
                                        Map<String, Integer> topicCounter,
                                        Map<String, Integer> subjectFallbackCounter) {
        Map<String, Object> metadata = readMetadata(record.getMetadataJson());
        Long subjectId = asLong(metadata.get("subjectId"));
        String subjectName = asString(metadata.get("subjectName"));
        if (!StringUtils.hasText(subjectName) && subjectId != null && subjectMap.containsKey(subjectId)) {
            subjectName = subjectMap.get(subjectId).getName();
        }
        if (!StringUtils.hasText(subjectName)) {
            subjectName = "未识别学科";
        }
        Long subjectKey = subjectId != null ? subjectId : -1L;
        SubjectStat stat = subjectStatMap.get(subjectKey);
        if (stat == null) {
            stat = new SubjectStat(subjectId, subjectName);
        }
        boolean documentActivity = DOCUMENT_SUMMARY_BIZ_TYPE.equals(record.getBizType());
        subjectStatMap.put(subjectKey, stat.increment(record.getCreateTime(), documentActivity));
        String topic = metadataTopic(metadata);
        mergeTopic(topicCounter, topic);
        if (!StringUtils.hasText(topic)) {
            subjectFallbackCounter.merge(subjectName, 1, Integer::sum);
        }
    }

    private void mergeTopic(Map<String, Integer> topicCounter, String topic) {
        if (StringUtils.hasText(topic)) {
            topicCounter.merge(topic, 1, Integer::sum);
        }
    }

    private String metadataTopic(Map<String, Object> metadata) {
        String topic = asString(metadata.get("topic"));
        if (!StringUtils.hasText(topic)) {
            topic = asString(metadata.get("fileName"));
        }
        if (!StringUtils.hasText(topic)) {
            return null;
        }
        String normalized = topic.trim();
        return normalized.length() > 40 ? normalized.substring(0, 40) + "..." : normalized;
    }

    private SummaryResponse toResponse(StudySummary entity) {
        SummaryResponse response = new SummaryResponse();
        response.setId(entity.getId());
        response.setPeriodType(entity.getPeriodType());
        response.setStartDate(entity.getStartDate() == null ? null : entity.getStartDate().toString());
        response.setEndDate(entity.getEndDate() == null ? null : entity.getEndDate().toString());
        response.setSummaryContent(entity.getSummaryContent());
        response.setSuggestions(entity.getSuggestions());
        response.setSubjectActivities(fromJson(entity.getSubjectActivitiesJson(),
                new TypeReference<List<SummaryResponse.SubjectActivity>>() {}));
        response.setFocusTopics(fromJson(entity.getFocusTopicsJson(),
                new TypeReference<List<String>>() {}));
        response.setExerciseSessionCount(entity.getExerciseSessionCount());
        response.setExerciseTotalQuestions(entity.getExerciseTotalQuestions());
        response.setExerciseCorrectCount(entity.getExerciseCorrectCount());
        response.setIsAutoGenerated(entity.getIsAutoGenerated());
        response.setCreateTime(entity.getCreateTime() == null ? null : entity.getCreateTime().format(DATE_TIME_FORMATTER));
        return response;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            log.warn("JSON 序列化失败", e);
            return null;
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type) {
        if (!StringUtils.hasText(json)) return null;
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("JSON 反序列化失败", e);
            return null;
        }
    }

    private String buildSummaryPrompt(String periodType,
                                      DateRange dateRange,
                                      int totalQaRecords,
                                      List<SummaryResponse.SubjectActivity> activities,
                                      List<String> focusTopics,
                                      ExerciseStat exerciseStat,
                                      int documentSummaryCount,
                                      List<String> documentHighlights) {
        StringBuilder builder = new StringBuilder();
        builder.append("请根据以下学习数据，生成简洁的中文学习总结，内容包括：整体投入、主要学科表现、练习情况、文档学习吸收情况、近期重点、下一步建议。")
                .append("\n统计周期：")
                .append(periodType)
                .append("，时间范围：")
                .append(dateRange.startDate())
                .append(" 至 ")
                .append(dateRange.endDate())
                .append("。\n问答总次数：")
                .append(totalQaRecords)
                .append("。\n学科分布：");
        if (activities.isEmpty()) {
            builder.append("暂无有效学习记录。\n");
        } else {
            for (SummaryResponse.SubjectActivity item : activities) {
                builder.append("\n- ")
                        .append(item.getSubjectName())
                        .append("：活跃 ")
                        .append(item.getActivityCount())
                        .append(" 次");
                if (item.getDocumentCount() != null && item.getDocumentCount() > 0) {
                    builder.append("，其中文档学习 ").append(item.getDocumentCount()).append(" 次");
                }
                builder.append("，最近活跃：")
                        .append(item.getLastActiveAt());
            }
            builder.append("\n近期重点：")
                    .append(focusTopics.isEmpty() ? "暂无" : String.join("、", focusTopics))
                    .append("。\n");
        }
        builder.append("练习概况：共完成 ")
                .append(exerciseStat.sessionCount())
                .append(" 次练习，答题 ")
                .append(exerciseStat.totalQuestions())
                .append(" 道，答对 ")
                .append(exerciseStat.correctCount())
                .append(" 道");
        if (exerciseStat.totalQuestions() > 0) {
            int rate = exerciseStat.correctCount() * 100 / exerciseStat.totalQuestions();
            builder.append("，正确率 ").append(rate).append("%");
        }
        builder.append("，新增错题 ").append(exerciseStat.newWrongCount()).append(" 道。\n")
                .append("文档学习：共完成 ")
                .append(documentSummaryCount)
                .append(" 次文档摘要学习");
        if (!documentHighlights.isEmpty()) {
            builder.append("，重点文档主题：").append(String.join("、", documentHighlights));
        }
        builder.append("。\n请避免空泛套话，尽量结合以上统计信息（问答、练习、文档学习）输出实质性建议。\n");
        return builder.toString();
    }

    private DateRange resolveDateRange(String periodType) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate;
        switch (periodType) {
            case "DAY" -> startDate = endDate;
            case "WEEK" -> startDate = endDate.minusDays(6);
            case "MONTH" -> startDate = endDate.minusDays(29);
            default -> throw new BusinessException(400, "不支持的周期类型");
        }
        return new DateRange(startDate, endDate, startDate.atStartOfDay(), endDate.atTime(LocalTime.MAX));
    }

    private String normalizePeriodType(String periodType) {
        if (!StringUtils.hasText(periodType)) {
            throw new BusinessException(400, "周期类型不能为空");
        }
        return periodType.trim().toUpperCase(Locale.ROOT);
    }

    private Map<String, Object> readMetadata(String metadataJson) {
        if (!StringUtils.hasText(metadataJson)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(metadataJson, new TypeReference<>() {});
        } catch (Exception exception) {
            log.warn("学习记录 metadata 解析失败，json={}", metadataJson, exception);
            return Map.of();
        }
    }

    private Long asLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private int asInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number number) return number.intValue();
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private record DateRange(LocalDate startDate, LocalDate endDate, LocalDateTime startDateTime, LocalDateTime endDateTime) {
    }

    private record SubjectStat(Long subjectId, String subjectName, int activityCount, int documentCount, LocalDateTime lastActiveAt) {
        private SubjectStat(Long subjectId, String subjectName) {
            this(subjectId, subjectName, 0, 0, null);
        }

        private SubjectStat increment(LocalDateTime createTime, boolean documentActivity) {
            LocalDateTime latest = lastActiveAt == null || (createTime != null && createTime.isAfter(lastActiveAt)) ? createTime : lastActiveAt;
            return new SubjectStat(subjectId, subjectName, activityCount + 1, documentCount + (documentActivity ? 1 : 0), latest);
        }
    }

    private record ExerciseStat(int sessionCount, int totalQuestions, int correctCount, int newWrongCount) {
    }
}
