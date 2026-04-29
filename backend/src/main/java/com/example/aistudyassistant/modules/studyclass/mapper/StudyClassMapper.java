package com.example.aistudyassistant.modules.studyclass.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.dashboard.dto.TeacherClassSummaryRow;
import com.example.aistudyassistant.modules.studyclass.entity.StudyClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StudyClassMapper extends BaseMapper<StudyClass> {

    @Select("SELECT COALESCE(SUM(member_count), 0) FROM study_class")
    long sumMemberCount();

    @Select("""
            SELECT sc.id AS classId,
                   sc.name AS className,
                   COALESCE(sc.member_count, 0) AS memberCount,
                   COALESCE(ex.todayExercises, 0) AS todayExercises,
                   COALESCE(qa.todayQaCount, 0) AS todayQaCount,
                   COALESCE(wq.totalWrongQuestions, 0) AS totalWrongQuestions
            FROM study_class sc
            LEFT JOIN (
                SELECT cm.class_id AS classId, COUNT(er.id) AS todayExercises
                FROM class_member cm
                JOIN exercise_record er ON er.user_id = cm.user_id
                WHERE er.create_time BETWEEN #{start} AND #{end}
                GROUP BY cm.class_id
            ) ex ON ex.classId = sc.id
            LEFT JOIN (
                SELECT cm.class_id AS classId, COUNT(sr.id) AS todayQaCount
                FROM class_member cm
                JOIN study_record sr ON sr.user_id = cm.user_id
                WHERE sr.biz_type = 'QA_CHAT'
                  AND sr.create_time BETWEEN #{start} AND #{end}
                GROUP BY cm.class_id
            ) qa ON qa.classId = sc.id
            LEFT JOIN (
                SELECT cm.class_id AS classId, COUNT(wq.id) AS totalWrongQuestions
                FROM class_member cm
                JOIN wrong_question wq ON wq.user_id = cm.user_id
                GROUP BY cm.class_id
            ) wq ON wq.classId = sc.id
            WHERE sc.creator_id = #{teacherId}
            ORDER BY sc.id DESC
            """)
    List<TeacherClassSummaryRow> selectTeacherClassSummary(@Param("teacherId") Long teacherId,
                                                           @Param("start") LocalDateTime start,
                                                           @Param("end") LocalDateTime end);
}
