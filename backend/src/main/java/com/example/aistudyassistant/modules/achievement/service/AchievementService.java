package com.example.aistudyassistant.modules.achievement.service;

import com.example.aistudyassistant.modules.achievement.dto.AchievementVO;

import java.util.List;

public interface AchievementService {
    List<AchievementVO> getAllAchievements(Long userId);

    void checkExerciseAchievements(Long userId, int exerciseCount);

    void checkWrongMasterAchievements(Long userId, int masteredCount);

    void checkStreakAchievements(Long userId, int streakDays);

    void checkPointsAchievements(Long userId, int totalPoints);

    void checkDailyLoginAchievements(Long userId, int totalDays);

    void unlockAchievement(Long userId, String achievementCode);
}
