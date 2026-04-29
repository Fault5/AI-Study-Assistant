package com.example.aistudyassistant.modules.studyclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.studyclass.dto.*;
import com.example.aistudyassistant.modules.studyclass.entity.ClassMember;
import com.example.aistudyassistant.modules.studyclass.entity.ClassReport;
import com.example.aistudyassistant.modules.studyclass.entity.StudyClass;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassMemberMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassReportMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.StudyClassMapper;
import com.example.aistudyassistant.modules.studyclass.service.StudyClassService;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StudyClassServiceImpl implements StudyClassService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StudyClassMapper studyClassMapper;
    private final ClassMemberMapper classMemberMapper;
    private final ClassReportMapper classReportMapper;
    private final SysUserMapper sysUserMapper;
    private final ObjectMapper objectMapper;

    public StudyClassServiceImpl(StudyClassMapper studyClassMapper,
                                 ClassMemberMapper classMemberMapper,
                                 ClassReportMapper classReportMapper,
                                 SysUserMapper sysUserMapper,
                                 ObjectMapper objectMapper) {
        this.studyClassMapper = studyClassMapper;
        this.classMemberMapper = classMemberMapper;
        this.classReportMapper = classReportMapper;
        this.sysUserMapper = sysUserMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public ClassVO create(Long userId, String roleCode, ClassCreateRequest request) {
        // 只有管理员和老师可以创建班级
        if (!"ADMIN".equals(roleCode) && !"TEACHER".equals(roleCode)) {
            throw new BusinessException(403, "只有老师或管理员可以创建班级");
        }

        StudyClass studyClass = new StudyClass();
        studyClass.setName(request.getName());
        studyClass.setDescription(request.getDescription());
        studyClass.setInviteCode(generateInviteCode());
        studyClass.setCreatorId(userId);
        studyClass.setMemberCount(1);
        studyClass.setCreatedAt(LocalDateTime.now());
        studyClass.setUpdatedAt(LocalDateTime.now());
        studyClassMapper.insert(studyClass);

        ClassMember ownerMember = new ClassMember();
        ownerMember.setClassId(studyClass.getId());
        ownerMember.setUserId(userId);
        ownerMember.setRole("OWNER");
        ownerMember.setJoinedAt(LocalDateTime.now());
        classMemberMapper.insert(ownerMember);

        return toVO(studyClass, userId);
    }

    @Override
    public ClassVO getById(Long userId, Long classId) {
        StudyClass studyClass = getClass(classId);
        validateMembership(userId, classId);
        return toVO(studyClass, userId);
    }

    @Override
    public List<ClassVO> listMyClasses(Long userId) {
        List<ClassMember> memberships = classMemberMapper.selectList(
                new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getUserId, userId));

        List<ClassVO> result = new ArrayList<>();
        for (ClassMember member : memberships) {
            StudyClass studyClass = studyClassMapper.selectById(member.getClassId());
            if (studyClass != null) {
                result.add(toVO(studyClass, userId));
            }
        }
        return result;
    }

    @Override
    public List<ClassVO> listAllClasses() {
        List<StudyClass> allClasses = studyClassMapper.selectList(null);
        return allClasses.stream().map(cls -> toVO(cls, cls.getCreatorId())).toList();
    }

    @Override
    @Transactional
    public ClassMemberVO join(Long userId, String inviteCode) {
        StudyClass studyClass = studyClassMapper.selectOne(
                new LambdaQueryWrapper<StudyClass>().eq(StudyClass::getInviteCode, inviteCode));

        if (studyClass == null) {
            throw new BusinessException(404, "邀请码无效");
        }

        ClassMember existing = classMemberMapper.selectOne(
                new LambdaQueryWrapper<ClassMember>()
                        .eq(ClassMember::getClassId, studyClass.getId())
                        .eq(ClassMember::getUserId, userId));

        if (existing != null) {
            throw new BusinessException(400, "您已经在该班级中");
        }

        ClassMember newMember = new ClassMember();
        newMember.setClassId(studyClass.getId());
        newMember.setUserId(userId);
        newMember.setRole("MEMBER");
        newMember.setJoinedAt(LocalDateTime.now());
        classMemberMapper.insert(newMember);

        studyClass.setMemberCount(studyClass.getMemberCount() + 1);
        studyClass.setUpdatedAt(LocalDateTime.now());
        studyClassMapper.updateById(studyClass);

        SysUser user = sysUserMapper.selectById(userId);
        ClassMemberVO vo = new ClassMemberVO();
        vo.setId(newMember.getId());
        vo.setUserId(userId);
        vo.setNickname(user != null ? user.getNickname() : "");
        vo.setAvatarUrl(user != null ? user.getAvatarUrl() : null);
        vo.setRole("MEMBER");
        vo.setJoinedAt(newMember.getJoinedAt().format(FORMATTER));
        return vo;
    }

    @Override
    public List<ClassMemberVO> getMembers(Long userId, Long classId) {
        validateMembership(userId, classId);

        List<ClassMember> members = classMemberMapper.selectList(
                new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));

        List<Long> userIds = members.stream().map(ClassMember::getUserId).toList();
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            sysUserMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }

        return members.stream().map(m -> {
            ClassMemberVO vo = new ClassMemberVO();
            vo.setId(m.getId());
            vo.setUserId(m.getUserId());
            SysUser user = userMap.get(m.getUserId());
            vo.setNickname(user != null ? user.getNickname() : "");
            vo.setAvatarUrl(user != null ? user.getAvatarUrl() : null);
            vo.setRole(m.getRole());
            vo.setJoinedAt(m.getJoinedAt().format(FORMATTER));
            return vo;
        }).toList();
    }

    @Override
    public ClassReportVO getReport(Long userId, Long classId, String reportType) {
        validateMembership(userId, classId);

        LocalDate today = LocalDate.now();
        LocalDate startDate;
        switch (reportType != null ? reportType : "WEEK") {
            case "DAY" -> startDate = today;
            case "MONTH" -> startDate = today.minusMonths(1);
            default -> startDate = today.minusWeeks(1);
        }

        ClassReport report = classReportMapper.selectOne(
                new LambdaQueryWrapper<ClassReport>()
                        .eq(ClassReport::getClassId, classId)
                        .eq(ClassReport::getReportType, reportType)
                        .ge(ClassReport::getStartDate, startDate.atStartOfDay())
                        .orderByDesc(ClassReport::getCreatedAt)
                        .last("LIMIT 1"));

        ClassReportVO vo = new ClassReportVO();
        if (report != null) {
            vo.setId(report.getId());
            vo.setReportType(report.getReportType());
            vo.setStartDate(report.getStartDate().format(DateTimeFormatter.ISO_DATE));
            vo.setEndDate(report.getEndDate().format(DateTimeFormatter.ISO_DATE));
            if (StringUtils.hasText(report.getContentJson())) {
                try {
                    vo.setContent(objectMapper.readValue(report.getContentJson(), Object.class));
                } catch (Exception e) {
                    vo.setContent(report.getContentJson());
                }
            }
            vo.setCreatedAt(report.getCreatedAt().format(FORMATTER));
        }
        return vo;
    }

    @Override
    @Transactional
    public void leave(Long userId, Long classId) {
        StudyClass studyClass = getClass(classId);

        if (studyClass.getCreatorId().equals(userId)) {
            throw new BusinessException(400, "创建者不能退出班级，请先转让班级或删除班级");
        }

        ClassMember member = getMember(userId, classId);
        classMemberMapper.deleteById(member);

        studyClass.setMemberCount(Math.max(0, studyClass.getMemberCount() - 1));
        studyClass.setUpdatedAt(LocalDateTime.now());
        studyClassMapper.updateById(studyClass);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long classId) {
        StudyClass studyClass = getClass(classId);

        if (!studyClass.getCreatorId().equals(userId)) {
            throw new BusinessException(403, "只有班级创建者才能删除班级");
        }

        classMemberMapper.delete(new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));
        classReportMapper.delete(new LambdaQueryWrapper<ClassReport>().eq(ClassReport::getClassId, classId));
        studyClassMapper.deleteById(classId);
    }

    @Override
    @Transactional
    public void adminDelete(Long classId) {
        StudyClass studyClass = getClass(classId);
        classMemberMapper.delete(new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));
        classReportMapper.delete(new LambdaQueryWrapper<ClassReport>().eq(ClassReport::getClassId, classId));
        studyClassMapper.deleteById(classId);
    }

    private String generateInviteCode() {
        Random random = new Random();
        return String.format("%06d", random.nextInt(1000000));
    }

    private StudyClass getClass(Long classId) {
        StudyClass studyClass = studyClassMapper.selectById(classId);
        if (studyClass == null) {
            throw new BusinessException(404, "班级不存在");
        }
        return studyClass;
    }

    private void validateMembership(Long userId, Long classId) {
        ClassMember member = getMember(userId, classId);
        if (member == null) {
            throw new BusinessException(403, "您不是该班级成员");
        }
    }

    private ClassMember getMember(Long userId, Long classId) {
        return classMemberMapper.selectOne(
                new LambdaQueryWrapper<ClassMember>()
                        .eq(ClassMember::getUserId, userId)
                        .eq(ClassMember::getClassId, classId));
    }

    private ClassVO toVO(StudyClass studyClass, Long userId) {
        ClassVO vo = new ClassVO();
        vo.setId(studyClass.getId());
        vo.setName(studyClass.getName());
        vo.setDescription(studyClass.getDescription());
        vo.setInviteCode(studyClass.getInviteCode());
        vo.setCreatorId(studyClass.getCreatorId());
        SysUser creator = sysUserMapper.selectById(studyClass.getCreatorId());
        vo.setCreatorName(creator != null ? creator.getNickname() : "");
        vo.setMemberCount(studyClass.getMemberCount());
        vo.setIsOwner(studyClass.getCreatorId().equals(userId) ? 1 : 0);
        vo.setCreatedAt(studyClass.getCreatedAt().format(FORMATTER));
        return vo;
    }
}
