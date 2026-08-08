package com.example.aistudyassistant.modules.studyclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.toolkit.Db;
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
import com.example.aistudyassistant.modules.studyclass.entity.ClassPost;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassPostMapper;
import com.example.aistudyassistant.modules.message.entity.Message;
import com.example.aistudyassistant.modules.message.mapper.MessageMapper;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.LinkedHashMap;

@Service
public class StudyClassServiceImpl implements StudyClassService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StudyClassMapper studyClassMapper;
    private final ClassMemberMapper classMemberMapper;
    private final ClassReportMapper classReportMapper;
    private final ClassPostMapper classPostMapper;
    private final MessageMapper messageMapper;
    private final SysUserMapper sysUserMapper;
    private final ObjectMapper objectMapper;

    public StudyClassServiceImpl(StudyClassMapper studyClassMapper,
                                 ClassMemberMapper classMemberMapper,
                                 ClassReportMapper classReportMapper,
                                 ClassPostMapper classPostMapper,
                                 MessageMapper messageMapper,
                                 SysUserMapper sysUserMapper,
                                 ObjectMapper objectMapper) {
        this.studyClassMapper = studyClassMapper;
        this.classMemberMapper = classMemberMapper;
        this.classReportMapper = classReportMapper;
        this.classPostMapper = classPostMapper;
        this.messageMapper = messageMapper;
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

        if (memberships.isEmpty()) {
            return List.of();
        }

        List<Long> classIds = memberships.stream().map(ClassMember::getClassId).distinct().toList();
        List<StudyClass> classes = studyClassMapper.selectBatchIds(classIds);

        Map<Long, SysUser> creatorMap = batchLoadCreators(classes);
        return classes.stream()
                .map(cls -> toVO(cls, userId, creatorMap))
                .toList();
    }

    @Override
    public List<ClassVO> listAllClasses() {
        List<StudyClass> allClasses = studyClassMapper.selectList(null);
        Map<Long, SysUser> creatorMap = batchLoadCreators(allClasses);
        return allClasses.stream().map(cls -> toVO(cls, cls.getCreatorId(), creatorMap)).toList();
    }

    private Map<Long, SysUser> batchLoadCreators(List<StudyClass> classes) {
        List<Long> creatorIds = classes.stream()
                .map(StudyClass::getCreatorId)
                .distinct()
                .toList();
        if (creatorIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, SysUser> map = new HashMap<>();
        sysUserMapper.selectBatchIds(creatorIds).forEach(u -> map.put(u.getId(), u));
        return map;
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

        studyClassMapper.update(null, new LambdaUpdateWrapper<StudyClass>()
                .eq(StudyClass::getId, studyClass.getId())
                .setSql("member_count = member_count + 1")
                .set(StudyClass::getUpdatedAt, LocalDateTime.now()));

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

        if (report == null) {
            // Auto-generate basic report
            // 双重检查：并发场景下可能已有其他线程插入了报告
            ClassReport existing = classReportMapper.selectOne(
                    new LambdaQueryWrapper<ClassReport>()
                            .eq(ClassReport::getClassId, classId)
                            .eq(ClassReport::getReportType, reportType != null ? reportType : "WEEK")
                            .ge(ClassReport::getStartDate, startDate.atStartOfDay())
                            .orderByDesc(ClassReport::getCreatedAt)
                            .last("LIMIT 1"));
            if (existing != null) {
                report = existing;
            } else {
                report = new ClassReport();
                report.setClassId(classId);
                report.setReportType(reportType != null ? reportType : "WEEK");
                report.setStartDate(startDate.atStartOfDay());
                report.setEndDate(LocalDateTime.now());

                // Build basic stats
                Map<String, Object> stats = new LinkedHashMap<>();
                List<ClassMember> allMembers = classMemberMapper.selectList(
                        new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));
                stats.put("memberCount", allMembers.size());
                stats.put("reportType", reportType != null ? reportType : "WEEK");
                stats.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

                try {
                    report.setContentJson(objectMapper.writeValueAsString(stats));
                } catch (Exception e) {
                    report.setContentJson("{}");
                }
                report.setCreatedAt(LocalDateTime.now());
                classReportMapper.insert(report);
            }
        }

        ClassReportVO vo = new ClassReportVO();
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

    @Override
    @Transactional
    public void kickMember(Long operatorId, Long classId, Long targetUserId) {
        StudyClass studyClass = getClass(classId);
        if (!studyClass.getCreatorId().equals(operatorId)) {
            throw new BusinessException(403, "只有班级创建者才能移除成员");
        }
        if (studyClass.getCreatorId().equals(targetUserId)) {
            throw new BusinessException(400, "不能移除自己");
        }
        ClassMember member = getMember(targetUserId, classId);
        if (member == null) {
            throw new BusinessException(404, "该用户不是班级成员");
        }
        classMemberMapper.deleteById(member);
        studyClass.setMemberCount(Math.max(0, studyClass.getMemberCount() - 1));
        studyClass.setUpdatedAt(LocalDateTime.now());
        studyClassMapper.updateById(studyClass);
    }

    @Override
    @Transactional
    public void assignExercise(Long operatorId, Long classId, java.util.Map<String, Object> assignment) {
        StudyClass studyClass = getClass(classId);
        if (!studyClass.getCreatorId().equals(operatorId)) {
            throw new BusinessException(403, "只有班级创建者才能布置练习");
        }

        String title = (String) assignment.getOrDefault("title", "班级练习");
        String description = (String) assignment.getOrDefault("description", "");

        // 构建练习配置 JSON
        java.util.Map<String, Object> exerciseConfig = new LinkedHashMap<>();
        if (assignment.get("subjectId") != null) {
            exerciseConfig.put("subjectId", assignment.get("subjectId"));
        }
        if (assignment.get("subjectName") != null) {
            exerciseConfig.put("subjectName", assignment.get("subjectName"));
        }
        if (assignment.get("topic") != null) {
            exerciseConfig.put("topic", assignment.get("topic"));
        }
        if (assignment.get("questionType") != null) {
            exerciseConfig.put("questionType", assignment.get("questionType"));
        }
        if (assignment.get("difficulty") != null) {
            exerciseConfig.put("difficulty", assignment.get("difficulty"));
        }
        if (assignment.get("questionCount") != null) {
            exerciseConfig.put("questionCount", assignment.get("questionCount"));
        }

        String exerciseConfigJson = null;
        try {
            if (!exerciseConfig.isEmpty()) {
                exerciseConfigJson = objectMapper.writeValueAsString(exerciseConfig);
            }
        } catch (Exception ignored) {
            // 配置序列化失败时仅存文本
        }

        List<ClassMember> members = classMemberMapper.selectList(
            new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));

        // Create a class post as the assignment announcement
        ClassPost post = new ClassPost();
        post.setClassId(classId);
        post.setUserId(operatorId);
        post.setTitle("📋 练习布置：" + title);
        post.setContent(description);
        post.setPostType("EXERCISE_ASSIGNMENT");
        post.setExerciseConfigJson(exerciseConfigJson);
        post.setCreateTime(LocalDateTime.now());
        classPostMapper.insert(post);

        // 批量发送通知
        List<Message> messages = new ArrayList<>();
        for (ClassMember member : members) {
            if (!member.getUserId().equals(operatorId)) {
                Message message = new Message();
                message.setUserId(member.getUserId());
                message.setType("REMIND");
                message.setTitle("班级练习通知");
                message.setContent(studyClass.getName() + " 班级布置了新练习：" + title);
                message.setIsRead(0);
                message.setCreateTime(LocalDateTime.now());
                messages.add(message);
            }
        }
        if (!messages.isEmpty()) {
            Db.saveBatch(messages);
        }
    }

    @Override
    public Map<String, Object> getClassStats(Long userId, Long classId) {
        StudyClass studyClass = getClass(classId);

        // 成员数
        Long memberCount = classMemberMapper.selectCount(
                new LambdaQueryWrapper<ClassMember>().eq(ClassMember::getClassId, classId));

        // 布置练习数（EXERCISE_ASSIGNMENT 类型的帖子）
        Long exerciseCount = classPostMapper.selectCount(
                new LambdaQueryWrapper<ClassPost>()
                        .eq(ClassPost::getClassId, classId)
                        .eq(ClassPost::getPostType, "EXERCISE_ASSIGNMENT"));

        // 总帖子数
        Long postCount = classPostMapper.selectCount(
                new LambdaQueryWrapper<ClassPost>().eq(ClassPost::getClassId, classId));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("className", studyClass.getName());
        stats.put("totalMembers", memberCount != null ? memberCount : 0);
        stats.put("totalExercises", exerciseCount != null ? exerciseCount : 0);
        stats.put("totalPosts", postCount != null ? postCount : 0);
        stats.put("totalSubmissions", 0);  // 需要学生端提交后才有数据
        stats.put("avgScore", null);
        return stats;
    }

    private String generateInviteCode() {
        java.security.SecureRandom random = new java.security.SecureRandom();
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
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
        return toVO(studyClass, userId, null);
    }

    private ClassVO toVO(StudyClass studyClass, Long userId, Map<Long, SysUser> creatorMap) {
        ClassVO vo = new ClassVO();
        vo.setId(studyClass.getId());
        vo.setName(studyClass.getName());
        vo.setDescription(studyClass.getDescription());
        vo.setInviteCode(studyClass.getInviteCode());
        vo.setCreatorId(studyClass.getCreatorId());
        SysUser creator = creatorMap != null
                ? creatorMap.get(studyClass.getCreatorId())
                : sysUserMapper.selectById(studyClass.getCreatorId());
        vo.setCreatorName(creator != null ? creator.getNickname() : "");
        vo.setMemberCount(studyClass.getMemberCount());
        vo.setIsOwner(studyClass.getCreatorId().equals(userId) ? 1 : 0);
        vo.setCreatedAt(studyClass.getCreatedAt().format(FORMATTER));
        return vo;
    }
}
