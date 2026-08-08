package com.example.aistudyassistant.modules.studyclass.service;

import com.example.aistudyassistant.modules.studyclass.dto.*;

import java.util.List;

public interface StudyClassService {
    ClassVO create(Long userId, String roleCode, ClassCreateRequest request);

    ClassVO getById(Long userId, Long classId);

    List<ClassVO> listMyClasses(Long userId);

    List<ClassVO> listAllClasses();

    ClassMemberVO join(Long userId, String inviteCode);

    List<ClassMemberVO> getMembers(Long userId, Long classId);

    ClassReportVO getReport(Long userId, Long classId, String reportType);

    void leave(Long userId, Long classId);

    void delete(Long userId, Long classId);

    void adminDelete(Long classId);

    void kickMember(Long operatorId, Long classId, Long targetUserId);

    void assignExercise(Long operatorId, Long classId, java.util.Map<String, Object> assignment);

    java.util.Map<String, Object> getClassStats(Long userId, Long classId);
}
