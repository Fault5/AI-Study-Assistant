package com.example.aistudyassistant.modules.studyclass.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeCreateRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeRankingVO;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeSubmitRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeVO;
import com.example.aistudyassistant.modules.studyclass.dto.ClassPostCreateRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassPostVO;
import com.example.aistudyassistant.modules.studyclass.entity.ClassChallenge;
import com.example.aistudyassistant.modules.studyclass.entity.ClassChallengeSubmission;
import com.example.aistudyassistant.modules.studyclass.entity.ClassMember;
import com.example.aistudyassistant.modules.studyclass.entity.ClassPost;
import com.example.aistudyassistant.modules.studyclass.entity.StudyClass;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassChallengeMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassChallengeSubmissionMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassMemberMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.ClassPostMapper;
import com.example.aistudyassistant.modules.studyclass.mapper.StudyClassMapper;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClassCommunityService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StudyClassMapper studyClassMapper;
    private final ClassMemberMapper classMemberMapper;
    private final ClassPostMapper classPostMapper;
    private final ClassChallengeMapper classChallengeMapper;
    private final ClassChallengeSubmissionMapper classChallengeSubmissionMapper;
    private final SysUserMapper sysUserMapper;
    private final ObjectMapper objectMapper;

    public ClassCommunityService(StudyClassMapper studyClassMapper,
                                 ClassMemberMapper classMemberMapper,
                                 ClassPostMapper classPostMapper,
                                 ClassChallengeMapper classChallengeMapper,
                                 ClassChallengeSubmissionMapper classChallengeSubmissionMapper,
                                 SysUserMapper sysUserMapper,
                                 ObjectMapper objectMapper) {
        this.studyClassMapper = studyClassMapper;
        this.classMemberMapper = classMemberMapper;
        this.classPostMapper = classPostMapper;
        this.classChallengeMapper = classChallengeMapper;
        this.classChallengeSubmissionMapper = classChallengeSubmissionMapper;
        this.sysUserMapper = sysUserMapper;
        this.objectMapper = objectMapper;
    }

    public List<ClassPostVO> listPosts(Long userId, Long classId) {
        validateMembership(userId, classId);
        List<ClassPost> posts = classPostMapper.selectList(new LambdaQueryWrapper<ClassPost>()
                .eq(ClassPost::getClassId, classId)
                .orderByDesc(ClassPost::getCreateTime)
                .orderByDesc(ClassPost::getId));
        return toPostVOList(posts);
    }

    @Transactional
    public ClassPostVO createPost(Long userId, Long classId, ClassPostCreateRequest request) {
        validateMembership(userId, classId);
        ClassPost post = new ClassPost();
        post.setClassId(classId);
        post.setUserId(userId);
        post.setTitle(requireText(request.getTitle(), "帖子标题不能为空"));
        post.setContent(requireText(request.getContent(), "帖子内容不能为空"));
        classPostMapper.insert(post);
        return toPostVO(post);
    }

    @Transactional
    public void deletePost(Long userId, Long classId, Long postId) {
        validateMembership(userId, classId);
        ClassPost post = classPostMapper.selectById(postId);
        if (post == null || !classId.equals(post.getClassId())) {
            throw new BusinessException(404, "帖子不存在");
        }
        StudyClass studyClass = getClass(classId);
        if (!post.getUserId().equals(userId) && !studyClass.getCreatorId().equals(userId)) {
            throw new BusinessException(403, "只有帖子作者或班级创建者才能删除帖子");
        }
        classPostMapper.deleteById(postId);
    }

    @Transactional
    public void updatePost(Long userId, Long classId, Long postId, ClassPostCreateRequest request) {
        validateMembership(userId, classId);
        ClassPost post = classPostMapper.selectById(postId);
        if (post == null || !classId.equals(post.getClassId())) {
            throw new BusinessException(404, "帖子不存在");
        }
        StudyClass studyClass = getClass(classId);
        if (!post.getUserId().equals(userId) && !studyClass.getCreatorId().equals(userId)) {
            throw new BusinessException(403, "只有帖子作者或班级创建者才能编辑帖子");
        }
        post.setTitle(requireText(request.getTitle(), "帖子标题不能为空"));
        post.setContent(requireText(request.getContent(), "帖子内容不能为空"));
        post.setUpdateTime(LocalDateTime.now());
        classPostMapper.updateById(post);
    }

    public List<ClassChallengeVO> listChallenges(Long userId, Long classId) {
        validateMembership(userId, classId);
        List<ClassChallenge> challenges = classChallengeMapper.selectList(new LambdaQueryWrapper<ClassChallenge>()
                .eq(ClassChallenge::getClassId, classId)
                .orderByDesc(ClassChallenge::getCreateTime)
                .orderByDesc(ClassChallenge::getId));

        List<ClassChallengeSubmission> mySubmissions = classChallengeSubmissionMapper.selectList(new LambdaQueryWrapper<ClassChallengeSubmission>()
                .eq(ClassChallengeSubmission::getClassId, classId)
                .eq(ClassChallengeSubmission::getUserId, userId));
        Map<Long, ClassChallengeSubmission> myBestMap = new HashMap<>();
        for (ClassChallengeSubmission submission : mySubmissions) {
            ClassChallengeSubmission current = myBestMap.get(submission.getChallengeId());
            if (current == null || safeScore(submission) > safeScore(current)) {
                myBestMap.put(submission.getChallengeId(), submission);
            }
        }

        List<Long> creatorIds = challenges.stream().map(ClassChallenge::getCreatorId).distinct().toList();
        Map<Long, SysUser> creatorMap = new HashMap<>();
        if (!creatorIds.isEmpty()) {
            sysUserMapper.selectBatchIds(creatorIds).forEach(u -> creatorMap.put(u.getId(), u));
        }

        return challenges.stream().map(challenge -> {
            ClassChallengeVO vo = new ClassChallengeVO();
            vo.setId(challenge.getId());
            vo.setClassId(challenge.getClassId());
            vo.setCreatorId(challenge.getCreatorId());
            SysUser creator = creatorMap.get(challenge.getCreatorId());
            vo.setCreatorName(creator != null ? creator.getNickname() : "");
            vo.setTitle(challenge.getTitle());
            vo.setDescription(challenge.getDescription());
            vo.setDeadline(challenge.getDeadline() == null ? null : challenge.getDeadline().toString());
            vo.setStatus(challenge.getStatus());
            ClassChallengeSubmission myBest = myBestMap.get(challenge.getId());
            if (myBest != null) {
                vo.setBestScore(myBest.getScore());
                vo.setMyComment(myBest.getComment());
            }
            return vo;
        }).toList();
    }

    @Transactional
    public ClassChallengeVO createChallenge(Long userId, Long classId, ClassChallengeCreateRequest request) {
        StudyClass studyClass = getClass(classId);
        if (!userId.equals(studyClass.getCreatorId())) {
            throw new BusinessException(403, "仅班级创建者可发起挑战");
        }
        ClassChallenge challenge = new ClassChallenge();
        challenge.setClassId(classId);
        challenge.setCreatorId(userId);
        challenge.setTitle(requireText(request.getTitle(), "挑战标题不能为空"));
        challenge.setDescription(requireText(request.getDescription(), "挑战描述不能为空"));
        try {
            challenge.setDeadline(LocalDate.parse(request.getDeadline()));
        } catch (Exception exception) {
            throw new BusinessException(400, "截止日期格式不正确，请使用 yyyy-MM-dd");
        }
        challenge.setStatus(1);
        classChallengeMapper.insert(challenge);

        SysUser creator = sysUserMapper.selectById(challenge.getCreatorId());
        ClassChallengeVO vo = new ClassChallengeVO();
        vo.setId(challenge.getId());
        vo.setClassId(challenge.getClassId());
        vo.setCreatorId(challenge.getCreatorId());
        vo.setCreatorName(creator != null ? creator.getNickname() : "");
        vo.setTitle(challenge.getTitle());
        vo.setDescription(challenge.getDescription());
        vo.setDeadline(challenge.getDeadline() == null ? null : challenge.getDeadline().toString());
        vo.setStatus(challenge.getStatus());
        return vo;
    }

    @Transactional
    public void submitChallenge(Long userId, Long classId, Long challengeId, ClassChallengeSubmitRequest request) {
        validateMembership(userId, classId);
        ClassChallenge challenge = classChallengeMapper.selectById(challengeId);
        if (challenge == null || !classId.equals(challenge.getClassId())) {
            throw new BusinessException(404, "挑战不存在");
        }
        if (challenge.getStatus() == null || challenge.getStatus() != 1) {
            throw new BusinessException(400, "该挑战已关闭");
        }
        if (challenge.getDeadline() != null && LocalDate.now().isAfter(challenge.getDeadline())) {
            throw new BusinessException(400, "挑战已截止，无法提交");
        }

        ClassChallengeSubmission submission = new ClassChallengeSubmission();
        submission.setClassId(classId);
        submission.setChallengeId(challengeId);
        submission.setUserId(userId);
        submission.setScore(request.getScore());
        submission.setComment(StringUtils.hasText(request.getComment()) ? request.getComment().trim() : null);
        submission.setSubmitTime(LocalDateTime.now());
        classChallengeSubmissionMapper.insert(submission);
    }

    public List<ClassChallengeRankingVO> getChallengeRankings(Long userId, Long classId, Long challengeId) {
        validateMembership(userId, classId);
        ClassChallenge challenge = classChallengeMapper.selectById(challengeId);
        if (challenge == null || !classId.equals(challenge.getClassId())) {
            throw new BusinessException(404, "挑战不存在");
        }

        List<ClassChallengeSubmission> submissions = classChallengeSubmissionMapper.selectList(
                new LambdaQueryWrapper<ClassChallengeSubmission>()
                        .eq(ClassChallengeSubmission::getClassId, classId)
                        .eq(ClassChallengeSubmission::getChallengeId, challengeId)
                        .orderByDesc(ClassChallengeSubmission::getSubmitTime));

        List<Long> userIds = submissions.stream().map(ClassChallengeSubmission::getUserId).distinct().toList();
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            sysUserMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }

        Map<Long, ClassChallengeRankingVO> rankingMap = new HashMap<>();
        for (ClassChallengeSubmission submission : submissions) {
            ClassChallengeRankingVO ranking = rankingMap.get(submission.getUserId());
            if (ranking == null) {
                ranking = new ClassChallengeRankingVO();
                ranking.setUserId(submission.getUserId());
                SysUser user = userMap.get(submission.getUserId());
                ranking.setNickname(user != null ? user.getNickname() : "");
                ranking.setBestScore(safeScore(submission));
                ranking.setSubmitCount(1);
                rankingMap.put(submission.getUserId(), ranking);
            } else {
                ranking.setBestScore(Math.max(ranking.getBestScore(), safeScore(submission)));
                ranking.setSubmitCount(ranking.getSubmitCount() + 1);
            }
        }

        List<ClassChallengeRankingVO> rankings = new ArrayList<>(rankingMap.values());
        rankings.sort((a, b) -> Integer.compare(b.getBestScore(), a.getBestScore()));
        return rankings;
    }

    private List<ClassPostVO> toPostVOList(List<ClassPost> posts) {
        if (posts.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = posts.stream().map(ClassPost::getUserId).distinct().toList();
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            sysUserMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getId(), u));
        }
        return posts.stream().map(post -> toPostVO(post, userMap)).toList();
    }

    private ClassPostVO toPostVO(ClassPost post) {
        return toPostVO(post, null);
    }

    private ClassPostVO toPostVO(ClassPost post, Map<Long, SysUser> userMap) {
        ClassPostVO vo = new ClassPostVO();
        vo.setId(post.getId());
        vo.setClassId(post.getClassId());
        vo.setUserId(post.getUserId());
        SysUser user = userMap != null ? userMap.get(post.getUserId()) : sysUserMapper.selectById(post.getUserId());
        vo.setNickname(user != null ? user.getNickname() : "");
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setPostType(post.getPostType() != null ? post.getPostType() : "NORMAL");
        if (StringUtils.hasText(post.getExerciseConfigJson())) {
            try {
                vo.setExerciseConfig(objectMapper.readValue(post.getExerciseConfigJson(), Object.class));
            } catch (Exception ignored) {
                vo.setExerciseConfig(null);
            }
        }
        vo.setCreateTime(post.getCreateTime() == null ? null : post.getCreateTime().format(DATE_TIME_FORMATTER));
        return vo;
    }

    private int safeScore(ClassChallengeSubmission submission) {
        return submission.getScore() == null ? 0 : submission.getScore();
    }

    private void validateMembership(Long userId, Long classId) {
        getClass(classId);
        ClassMember member = classMemberMapper.selectOne(new LambdaQueryWrapper<ClassMember>()
                .eq(ClassMember::getClassId, classId)
                .eq(ClassMember::getUserId, userId)
                .last("limit 1"));
        if (member == null) {
            throw new BusinessException(403, "您不是该班级成员");
        }
    }

    private StudyClass getClass(Long classId) {
        StudyClass studyClass = studyClassMapper.selectById(classId);
        if (studyClass == null) {
            throw new BusinessException(404, "班级不存在");
        }
        return studyClass;
    }

    private String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(400, message);
        }
        return value.trim();
    }
}
