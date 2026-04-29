package com.example.aistudyassistant.modules.achievement.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.achievement.dto.AchievementVO;
import com.example.aistudyassistant.modules.achievement.entity.Achievement;
import com.example.aistudyassistant.modules.achievement.entity.UserAchievement;
import com.example.aistudyassistant.modules.achievement.mapper.AchievementMapper;
import com.example.aistudyassistant.modules.achievement.mapper.UserAchievementMapper;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import com.example.aistudyassistant.modules.message.service.MessageService;
import com.example.aistudyassistant.modules.points.service.PointsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AchievementServiceImpl implements AchievementService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AchievementMapper achievementMapper;
    private final UserAchievementMapper userAchievementMapper;
    private final PointsService pointsService;
    private final MessageService messageService;

    public AchievementServiceImpl(AchievementMapper achievementMapper,
                                  UserAchievementMapper userAchievementMapper,
                                  PointsService pointsService,
                                  MessageService messageService) {
        this.achievementMapper = achievementMapper;
        this.userAchievementMapper = userAchievementMapper;
        this.pointsService = pointsService;
        this.messageService = messageService;
    }

    @Override
    public List<AchievementVO> getAllAchievements(Long userId) {
        List<Achievement> allAchievements = achievementMapper.selectList(null);
        List<UserAchievement> userAchievements = userAchievementMapper.selectList(
                new LambdaQueryWrapper<UserAchievement>().eq(UserAchievement::getUserId, userId));

        Map<Long, UserAchievement> earnedMap = userAchievements.stream()
                .collect(Collectors.toMap(UserAchievement::getAchievementId, ua -> ua));

        return allAchievements.stream().map(a -> toVO(a, earnedMap.get(a.getId()))).toList();
    }

    @Override
    public void checkExerciseAchievements(Long userId, int exerciseCount) {
        checkAchievement(userId, "EXERCISE_COUNT", exerciseCount, new String[]{"first_exercise", "exercise_10", "exercise_50", "exercise_100"});
    }

    @Override
    public void checkWrongMasterAchievements(Long userId, int masteredCount) {
        checkAchievement(userId, "WRONG_MASTER", masteredCount, new String[]{"wrong_master_10", "wrong_master_50"});
    }

    @Override
    public void checkStreakAchievements(Long userId, int streakDays) {
        checkAchievement(userId, "STREAK", streakDays, new String[]{"streak_7", "streak_30"});
    }

    @Override
    public void checkPointsAchievements(Long userId, int totalPoints) {
        checkAchievement(userId, "POINTS", totalPoints, new String[]{"points_500", "points_1000", "points_5000"});
    }

    @Override
    public void checkDailyLoginAchievements(Long userId, int totalDays) {
        checkAchievement(userId, "DAILY_LOGIN", totalDays, new String[]{"daily_login_7", "daily_login_30"});
    }

    @Override
    @Transactional
    public void unlockAchievement(Long userId, String achievementCode) {
        Achievement achievement = achievementMapper.selectOne(
                new LambdaQueryWrapper<Achievement>().eq(Achievement::getCode, achievementCode));

        if (achievement == null) return;

        UserAchievement existing = userAchievementMapper.selectOne(
                new LambdaQueryWrapper<UserAchievement>()
                        .eq(UserAchievement::getUserId, userId)
                        .eq(UserAchievement::getAchievementId, achievement.getId()));

        if (existing != null) return;

        UserAchievement userAchievement = new UserAchievement();
        userAchievement.setUserId(userId);
        userAchievement.setAchievementId(achievement.getId());
        userAchievement.setEarnedAt(LocalDateTime.now());
        userAchievementMapper.insert(userAchievement);

        if (achievement.getPointsReward() != null && achievement.getPointsReward() > 0) {
            pointsService.addPoints(userId, achievement.getPointsReward(), "ACHIEVEMENT",
                    achievement.getId(), "成就奖励：" + achievement.getName());
        }

        messageService.send(userId, "ACHIEVEMENT",
                "获得新成就：" + achievement.getName(),
                achievement.getDescription(),
                achievement.getId(), "ACHIEVEMENT");
    }

    private void checkAchievement(Long userId, String conditionType, int currentValue, String[] codes) {
        for (String code : codes) {
            Achievement achievement = achievementMapper.selectOne(
                    new LambdaQueryWrapper<Achievement>()
                            .eq(Achievement::getCode, code)
                            .eq(Achievement::getConditionType, conditionType));

            if (achievement != null && currentValue >= achievement.getConditionValue()) {
                unlockAchievement(userId, code);
            }
        }
    }

    private AchievementVO toVO(Achievement achievement, UserAchievement userAchievement) {
        AchievementVO vo = new AchievementVO();
        vo.setId(achievement.getId());
        vo.setCode(achievement.getCode());
        vo.setName(achievement.getName());
        vo.setDescription(achievement.getDescription());
        vo.setIconUrl(achievement.getIconUrl());
        vo.setPointsReward(achievement.getPointsReward());
        vo.setEarned(userAchievement != null ? 1 : 0);
        vo.setEarnedAt(userAchievement != null && userAchievement.getEarnedAt() != null
                ? userAchievement.getEarnedAt().format(FORMATTER) : null);
        return vo;
    }
}
