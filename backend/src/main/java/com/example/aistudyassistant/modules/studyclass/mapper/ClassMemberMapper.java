package com.example.aistudyassistant.modules.studyclass.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.aistudyassistant.modules.studyclass.entity.ClassMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ClassMemberMapper extends BaseMapper<ClassMember> {

    @Select({"<script>",
            "SELECT COUNT(er.id) ",
            "FROM exercise_record er ",
            "JOIN (SELECT DISTINCT user_id FROM class_member WHERE class_id IN ",
            "<foreach collection='classIds' item='classId' open='(' separator=',' close=')'>#{classId}</foreach>",
            ") members ON members.user_id = er.user_id ",
            "WHERE er.create_time BETWEEN #{start} AND #{end}",
            "</script>"})
    long countTodayExercisesByClassIds(@Param("classIds") List<Long> classIds,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT COUNT(sr.id) ",
            "FROM study_record sr ",
            "JOIN (SELECT DISTINCT user_id FROM class_member WHERE class_id IN ",
            "<foreach collection='classIds' item='classId' open='(' separator=',' close=')'>#{classId}</foreach>",
            ") members ON members.user_id = sr.user_id ",
            "WHERE sr.biz_type = 'QA_CHAT' AND sr.create_time BETWEEN #{start} AND #{end}",
            "</script>"})
    long countTodayQaByClassIds(@Param("classIds") List<Long> classIds,
                                @Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT COUNT(DISTINCT sr.user_id) ",
            "FROM study_record sr ",
            "JOIN (SELECT DISTINCT user_id FROM class_member WHERE class_id IN ",
            "<foreach collection='classIds' item='classId' open='(' separator=',' close=')'>#{classId}</foreach>",
            ") members ON members.user_id = sr.user_id ",
            "WHERE sr.create_time BETWEEN #{start} AND #{end}",
            "</script>"})
    long countDistinctActiveStudentsByClassIds(@Param("classIds") List<Long> classIds,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);

    @Select({"<script>",
            "SELECT COUNT(wq.id) ",
            "FROM wrong_question wq ",
            "JOIN (SELECT DISTINCT user_id FROM class_member WHERE class_id IN ",
            "<foreach collection='classIds' item='classId' open='(' separator=',' close=')'>#{classId}</foreach>",
            ") members ON members.user_id = wq.user_id ",
            "</script>"})
    long countWrongQuestionsByClassIds(@Param("classIds") List<Long> classIds);
}
