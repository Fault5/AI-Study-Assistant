package com.example.aistudyassistant.modules.exercise.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aistudyassistant.modules.exercise.dto.ExerciseQuestionResponse;
import com.example.aistudyassistant.modules.exercise.entity.QuestionBank;
import com.example.aistudyassistant.modules.exercise.mapper.QuestionBankMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;

/**
 * 题库沉淀服务：AI 生成的题目写入题库（按题干 MD5 去重），作答后回写使用次数与全站正确率。
 *
 * <p>{@code correctRate} 作为题目真实难度的观测值——AI 自标的 difficulty 只是出题者的预设，
 * 全站正确率才是用户实测难度，后续阶段（每日计划收益排序、SM-2 等）据此校准。
 */
@Service
public class QuestionBankService {

    private static final Logger log = LoggerFactory.getLogger(QuestionBankService.class);

    private final QuestionBankMapper questionBankMapper;
    private final ObjectMapper objectMapper;

    public QuestionBankService(QuestionBankMapper questionBankMapper, ObjectMapper objectMapper) {
        this.questionBankMapper = questionBankMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 将 AI 生成的一道题沉淀进题库。按题干 MD5 去重：
     * 已存在则复用（useCount + 1），否则插入新记录。失败不阻断出题流程。
     *
     * @return 该题在题库中的 id；保存失败时返回 null
     */
    public Long saveGeneratedQuestion(Long subjectId, Long knowledgePointId, String questionType,
                                      String difficulty, ExerciseQuestionResponse question) {
        try {
            String stemMd5 = md5(question.getStem());
            QuestionBank existing = questionBankMapper.selectOne(new LambdaQueryWrapper<QuestionBank>()
                    .eq(QuestionBank::getStemMd5, stemMd5)
                    .last("LIMIT 1"));
            if (existing != null) {
                questionBankMapper.update(null, new LambdaUpdateWrapper<QuestionBank>()
                        .eq(QuestionBank::getId, existing.getId())
                        .set(QuestionBank::getUseCount, (existing.getUseCount() == null ? 0 : existing.getUseCount()) + 1));
                return existing.getId();
            }

            QuestionBank bank = new QuestionBank();
            bank.setSubjectId(subjectId);
            bank.setKnowledgePointId(knowledgePointId);
            bank.setQuestionType(questionType);
            bank.setDifficulty(difficulty);
            bank.setStem(question.getStem());
            bank.setOptionsJson(writeOptionsJson(question));
            bank.setCorrectAnswer(question.getCorrectAnswer());
            bank.setAnalysis(question.getAnalysis());
            bank.setStemMd5(stemMd5);
            bank.setSource("AI_GENERATED");
            bank.setUseCount(1);
            bank.setCorrectRate(null);
            bank.setStatus("ACTIVE");
            questionBankMapper.insert(bank);
            return bank.getId();
        } catch (Exception e) {
            log.warn("题目入库失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 某道题被作答后，回写 useCount 并滚动更新全站正确率（指数滑动平均，保留最近表现）。
     */
    public void recordAnswer(Long questionId, boolean correct) {
        if (questionId == null) {
            return;
        }
        try {
            QuestionBank bank = questionBankMapper.selectById(questionId);
            if (bank == null) {
                return;
            }
            int useCount = (bank.getUseCount() == null ? 0 : bank.getUseCount()) + 1;
            double prevRate = bank.getCorrectRate() == null ? 0.5 : bank.getCorrectRate().doubleValue();
            // 指数滑动平均：新一次作答占 1/n 权重，保持平滑
            double newRate = prevRate + (correct ? 1.0 : 0.0) / useCount - prevRate / useCount;
            questionBankMapper.update(null, new LambdaUpdateWrapper<QuestionBank>()
                    .eq(QuestionBank::getId, questionId)
                    .set(QuestionBank::getUseCount, useCount)
                    .set(QuestionBank::getCorrectRate, BigDecimal.valueOf(newRate).setScale(3, RoundingMode.HALF_UP)));
        } catch (Exception e) {
            log.warn("题目作答回写失败: {}", e.getMessage());
        }
    }

    private String writeOptionsJson(ExerciseQuestionResponse question) {
        if (question.getOptions() == null || question.getOptions().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(question.getOptions());
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String md5(String text) {
        return text == null ? "" : DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8));
    }
}
