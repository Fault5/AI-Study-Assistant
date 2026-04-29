package com.example.aistudyassistant.modules.studyrecord.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.studyrecord.dto.DailyCountRow;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StudyRecordMapper extends BaseMapper<StudyRecord> {

    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS count
            FROM study_record
            WHERE user_id = #{userId}
              AND create_time BETWEEN #{start} AND #{end}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            ORDER BY day ASC
            """)
    List<DailyCountRow> countDailyByUserId(@Param("userId") Long userId,
                                           @Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);

    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS count
            FROM study_record
            WHERE user_id = #{userId}
              AND biz_type = #{bizType}
              AND create_time BETWEEN #{start} AND #{end}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            ORDER BY day ASC
            """)
    List<DailyCountRow> countDailyByUserIdAndBizType(@Param("userId") Long userId,
                                                     @Param("bizType") String bizType,
                                                     @Param("start") LocalDateTime start,
                                                     @Param("end") LocalDateTime end);

    @Select("""
            SELECT COUNT(DISTINCT user_id)
            FROM study_record
            WHERE create_time BETWEEN #{start} AND #{end}
            """)
    long countDistinctUsersByDateRange(@Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    @Select("""
            SELECT DISTINCT DATE_FORMAT(create_time, '%Y-%m-%d')
            FROM study_record
            WHERE user_id = #{userId}
              AND biz_type = #{bizType}
              AND create_time BETWEEN #{start} AND #{end}
            ORDER BY DATE(create_time) DESC
            """)
    List<String> selectDistinctDaysByUserIdAndBizType(@Param("userId") Long userId,
                                                      @Param("bizType") String bizType,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end);

    @Select("""
            SELECT COALESCE(SUM(duration_minutes), 0)
            FROM study_record
            WHERE user_id = #{userId}
              AND create_time BETWEEN #{start} AND #{end}
            """)
    long sumDurationMinutesByUserIdAndDateRange(@Param("userId") Long userId,
                                                @Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end);
}
