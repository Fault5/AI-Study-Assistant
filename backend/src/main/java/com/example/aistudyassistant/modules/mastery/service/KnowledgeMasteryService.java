package com.example.aistudyassistant.modules.mastery.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.mastery.dto.TopicMastery;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.temporal.ChronoUnit;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 按（学科, 知识点）动态计算学习者的掌握度：不落一张需要定时任务刷新的画像表，
 * 而是每次直接从 {@code exercise_record} 按需聚合——这个应用的练习记录量级
 * （单用户几百到几千条）完全不需要预计算，按需计算既简单又不存在"画像过期"的问题。
 *
 * <p>{@code exercise_record.topic} 是出题时由 AI 生成的自由文本，并非
 * {@code knowledge_point} 表的规范化外键，因此掌握度按这个自由文本分组，
 * 如实反映数据的实际形态，而不是假装存在一个更干净的知识点关联。
 */
@Service
public class KnowledgeMasteryService {

    /** 每过去一天，历史练习结果的权重按此比例衰减，越久远的表现对当前掌握度影响越小。 */
    private static final double DECAY_PER_DAY = 0.98;

    /** 低于这个练习次数时，掌握度分数仅供参考，不应作为"已确认薄弱"的依据。 */
    private static final int MIN_ATTEMPTS_FOR_CONFIDENCE = 3;

    private final ExerciseRecordMapper exerciseRecordMapper;

    public KnowledgeMasteryService(ExerciseRecordMapper exerciseRecordMapper) {
        this.exerciseRecordMapper = exerciseRecordMapper;
    }

    /**
     * 计算某用户（可选按学科筛选）在各知识点上的掌握度，按分数从低到高排序（最薄弱的在最前）。
     */
    public List<TopicMastery> computeMastery(Long userId, Long subjectId) {
        LambdaQueryWrapper<ExerciseRecord> wrapper = new LambdaQueryWrapper<ExerciseRecord>()
                .eq(ExerciseRecord::getUserId, userId)
                .eq(subjectId != null, ExerciseRecord::getSubjectId, subjectId)
                .isNotNull(ExerciseRecord::getIsCorrect);
        List<ExerciseRecord> records = exerciseRecordMapper.selectList(wrapper);

        Map<String, List<ExerciseRecord>> byTopic = records.stream()
                .filter(r -> StringUtils.hasText(r.getTopic()) || r.getKnowledgePointId() != null)
                .collect(Collectors.groupingBy(r -> {
                    // 按知识点 ID 分组（优先）：将同一考点的不同 AI 表述合并，避免画像碎片化
                    // 按 topic 文本分组（fallback）：保持对旧数据和未规范化记录的兼容
                    if (r.getKnowledgePointId() != null) {
                        return "kp_" + r.getKnowledgePointId();
                    }
                    return r.getTopic();
                }));

        List<TopicMastery> result = new ArrayList<>();
        byTopic.forEach((key, topicRecords) -> result.add(computeTopicMastery(displayName(key, topicRecords), topicRecords)));
        result.sort(Comparator.comparingDouble(TopicMastery::getMasteryScore));
        return result;
    }

    /**
     * 分组键是内部键（{@code kp_<id>}）时，展示名取组内第一条记录的真实 topic 文本；
     * 分组键本身是 topic 文本时（fallback 路径）原样返回。
     */
    private String displayName(String groupKey, List<ExerciseRecord> records) {
        if (!groupKey.startsWith("kp_")) {
            return groupKey;
        }
        return records.stream()
                .map(ExerciseRecord::getTopic)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(groupKey);
    }

    /**
     * 找出某学科下"已确认薄弱"（样本量足够且分数最低）的知识点；样本不足的知识点不会被
     * 当作薄弱点推荐，避免只做过一次练习就被"确诊"为薄弱。
     */
    public TopicMastery findWeakestConfidentTopic(Long userId, Long subjectId) {
        return computeMastery(userId, subjectId).stream()
                .filter(m -> Boolean.TRUE.equals(m.getConfident()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 根据掌握度分数推荐练习难度；没有足够数据时返回 null，由调用方决定默认难度。
     */
    public String suggestDifficulty(Double masteryScore) {
        if (masteryScore == null) {
            return null;
        }
        if (masteryScore < 0.4) {
            return "简单";
        }
        if (masteryScore < 0.7) {
            return "中等";
        }
        return "困难";
    }

    private TopicMastery computeTopicMastery(String topic, List<ExerciseRecord> records) {
        LocalDateTime now = LocalDateTime.now();
        double weightedCorrect = 0;
        double weightSum = 0;
        for (ExerciseRecord record : records) {
            long daysAgo = record.getCreateTime() != null
                    ? Math.max(0, ChronoUnit.DAYS.between(record.getCreateTime(), now))
                    : 0;
            double weight = Math.pow(DECAY_PER_DAY, daysAgo);
            weightSum += weight;
            if (Integer.valueOf(1).equals(record.getIsCorrect())) {
                weightedCorrect += weight;
            }
        }
        double score = weightSum > 0 ? weightedCorrect / weightSum : 0;
        ExerciseRecord sample = records.get(0);
        return new TopicMastery(
                sample.getSubjectId(),
                sample.getSubjectName(),
                topic,
                sample.getKnowledgePointId(),
                Math.round(score * 100) / 100.0,
                records.size(),
                records.size() >= MIN_ATTEMPTS_FOR_CONFIDENCE);
    }
}
