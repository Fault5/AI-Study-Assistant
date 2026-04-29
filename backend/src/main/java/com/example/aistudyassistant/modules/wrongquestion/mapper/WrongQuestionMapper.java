package com.example.aistudyassistant.modules.wrongquestion.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.dashboard.dto.KnowledgeRadarMetricRow;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionCountRow;
import com.example.aistudyassistant.modules.wrongquestion.dto.WrongQuestionExportRow;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {

    @Select("""
            SELECT subject_name AS subjectName,
                   COUNT(*) AS totalCount,
                   SUM(CASE WHEN mastered = 1 THEN 1 ELSE 0 END) AS masteredCount
            FROM wrong_question
            WHERE user_id = #{userId}
              AND subject_name IS NOT NULL
            GROUP BY subject_name
            ORDER BY totalCount DESC
            """)
    List<KnowledgeRadarMetricRow> selectKnowledgeRadarMetrics(@Param("userId") Long userId);

    @Select("""
            SELECT subject_name AS name, COUNT(*) AS count
            FROM wrong_question
            WHERE user_id = #{userId}
              AND mastered = #{mastered}
              AND subject_name IS NOT NULL
            GROUP BY subject_name
            ORDER BY count DESC
            """)
    List<WrongQuestionCountRow> countBySubjectName(@Param("userId") Long userId,
                                                   @Param("mastered") Integer mastered);

    @Select("""
            SELECT question_type AS name, COUNT(*) AS count
            FROM wrong_question
            WHERE user_id = #{userId}
              AND mastered = #{mastered}
              AND question_type IS NOT NULL
            GROUP BY question_type
            ORDER BY count DESC
            """)
    List<WrongQuestionCountRow> countByQuestionType(@Param("userId") Long userId,
                                                    @Param("mastered") Integer mastered);

    @Select("""
            SELECT subject_name AS subjectName,
                   question_type AS questionType,
                   question_stem AS questionStem,
                   user_answer AS userAnswer,
                   correct_answer AS correctAnswer,
                   analysis AS analysis,
                   wrong_count AS wrongCount,
                   CASE WHEN mastered = 1 THEN '已掌握' ELSE '未掌握' END AS mastered
            FROM wrong_question
            WHERE user_id = #{userId}
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<WrongQuestionExportRow> selectExportRows(@Param("userId") Long userId,
                                                  @Param("limit") int limit);
}
