package com.example.aistudyassistant.modules.exercise.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.dashboard.dto.SubjectCount;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.studyrecord.dto.DailyCountRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ExerciseRecordMapper extends BaseMapper<ExerciseRecord> {

    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS count
            FROM exercise_record
            WHERE user_id = #{userId}
              AND paper_id IS NOT NULL
              AND create_time BETWEEN #{start} AND #{end}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            ORDER BY day ASC
            """)
    List<DailyCountRow> countDailyByUserId(@Param("userId") Long userId,
                                           @Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);

    @Select("""
            SELECT subject_name AS subjectName, COUNT(*) AS count
            FROM exercise_record
            WHERE user_id = #{userId}
              AND subject_name IS NOT NULL
              AND paper_id IS NOT NULL
            GROUP BY subject_name
            ORDER BY count DESC
            LIMIT #{limit}
            """)
    List<SubjectCount> countSubjectDistributionByUserId(@Param("userId") Long userId,
                                                        @Param("limit") int limit);

    @Select("""
            SELECT COUNT(DISTINCT COALESCE(paper_id, id))
            FROM exercise_record
            WHERE user_id = #{userId}
              AND create_time BETWEEN #{start} AND #{end}
            """)
    long countDistinctPapersByUserIdAndDateRange(@Param("userId") Long userId,
                                                 @Param("start") LocalDateTime start,
                                                 @Param("end") LocalDateTime end);
}
