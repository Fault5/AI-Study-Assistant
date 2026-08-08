package com.example.aistudyassistant.modules.points.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aistudyassistant.modules.points.dto.PointLogVO;
import com.example.aistudyassistant.modules.points.dto.PointsVO;
import com.example.aistudyassistant.modules.points.entity.LevelConfig;
import com.example.aistudyassistant.modules.points.entity.PointLog;
import com.example.aistudyassistant.modules.points.entity.Points;
import com.example.aistudyassistant.modules.points.mapper.LevelConfigMapper;
import com.example.aistudyassistant.modules.points.mapper.PointLogMapper;
import com.example.aistudyassistant.modules.points.mapper.PointsMapper;
import com.example.aistudyassistant.modules.points.service.PointsService;
import com.example.aistudyassistant.modules.achievement.service.AchievementService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PointsServiceImpl implements PointsService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PointsMapper pointsMapper;
    private final PointLogMapper pointLogMapper;
    private final LevelConfigMapper levelConfigMapper;
    private final AchievementService achievementService;

    public PointsServiceImpl(PointsMapper pointsMapper,
                             PointLogMapper pointLogMapper,
                             LevelConfigMapper levelConfigMapper,
                             @Lazy AchievementService achievementService) {
        this.pointsMapper = pointsMapper;
        this.pointLogMapper = pointLogMapper;
        this.levelConfigMapper = levelConfigMapper;
        this.achievementService = achievementService;
    }

    @Override
    public PointsVO getPointsInfo(Long userId) {
        Points points = getOrCreatePoints(userId);
        LevelConfig levelConfig = getLevelConfig(points.getLevel());

        PointsVO vo = new PointsVO();
        vo.setUserId(userId);
        vo.setPoints(points.getPoints());
        vo.setLevel(points.getLevel());
        vo.setTotalPoints(points.getTotalPoints());
        vo.setLevelTitle(levelConfig != null ? levelConfig.getTitle() : "初学者");

        if (levelConfig != null) {
            vo.setNextLevelPoints(levelConfig.getMaxPoints());
            double progress = (points.getTotalPoints() - levelConfig.getMinPoints()) * 100.0
                    / (levelConfig.getMaxPoints() - levelConfig.getMinPoints());
            vo.setProgress(Math.min(progress, 100.0));
        } else {
            vo.setNextLevelPoints(100);
            vo.setProgress(0.0);
        }
        return vo;
    }

    @Override
    public List<PointLogVO> getPointLogs(Long userId, int page, int size) {
        Page<PointLog> pageResult = pointLogMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<PointLog>()
                        .eq(PointLog::getUserId, userId)
                        .orderByDesc(PointLog::getCreatedAt));

        return pageResult.getRecords().stream().map(this::toLogVO).toList();
    }

    @Override
    @Transactional
    public void addPoints(Long userId, Integer points, String type, Long bizId, String description) {
        if (points <= 0) return;

        // 幂等：同一 (user, type, bizId) 只加一次积分。
        // 防止接口重复调用（如反复"标记掌握"）刷积分；bizId 为空（如打卡类）不做幂等。
        if (bizId != null) {
            Long existing = pointLogMapper.selectCount(new LambdaQueryWrapper<PointLog>()
                    .eq(PointLog::getUserId, userId)
                    .eq(PointLog::getType, type)
                    .eq(PointLog::getBizId, bizId));
            if (existing != null && existing > 0) {
                return;
            }
        }

        Points userPoints = getOrCreatePoints(userId);
        userPoints.setPoints(userPoints.getPoints() + points);
        userPoints.setTotalPoints(userPoints.getTotalPoints() + points);
        pointsMapper.updateById(userPoints);

        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setPoints(points);
        log.setType(type);
        log.setBizId(bizId);
        log.setDescription(description);
        pointLogMapper.insert(log);

        checkAndUpdateLevel(userId);
        achievementService.checkPointsAchievements(userId, userPoints.getTotalPoints());
    }

    @Override
    @Transactional
    public void deductPoints(Long userId, Integer points, String type, Long bizId, String description) {
        if (points <= 0) return;

        Points userPoints = getOrCreatePoints(userId);
        int newPoints = Math.max(0, userPoints.getPoints() - points);
        userPoints.setPoints(newPoints);
        pointsMapper.updateById(userPoints);

        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setPoints(-points);
        log.setType(type);
        log.setBizId(bizId);
        log.setDescription(description);
        pointLogMapper.insert(log);
    }

    @Override
    @Transactional
    public void checkAndUpdateLevel(Long userId) {
        Points points = getOrCreatePoints(userId);
        LevelConfig config = levelConfigMapper.selectOne(
                new LambdaQueryWrapper<LevelConfig>()
                        .le(LevelConfig::getMinPoints, points.getTotalPoints())
                        .ge(LevelConfig::getMaxPoints, points.getTotalPoints())
                        .orderByDesc(LevelConfig::getLevel)
                        .last("LIMIT 1"));

        if (config != null && !config.getLevel().equals(points.getLevel())) {
            points.setLevel(config.getLevel());
            pointsMapper.updateById(points);
        }
    }

    private Points getOrCreatePoints(Long userId) {
        Points points = pointsMapper.selectOne(new LambdaQueryWrapper<Points>().eq(Points::getUserId, userId));
        if (points == null) {
            points = new Points();
            points.setUserId(userId);
            points.setPoints(0);
            points.setLevel(1);
            points.setTotalPoints(0);
            points.setCreatedAt(LocalDateTime.now());
            points.setUpdatedAt(LocalDateTime.now());
            pointsMapper.insert(points);
        }
        return points;
    }

    private LevelConfig getLevelConfig(Integer level) {
        if (level == null) return null;
        return levelConfigMapper.selectOne(new LambdaQueryWrapper<LevelConfig>()
                .eq(LevelConfig::getLevel, level));
    }

    private PointLogVO toLogVO(PointLog log) {
        PointLogVO vo = new PointLogVO();
        vo.setId(log.getId());
        vo.setPoints(log.getPoints());
        vo.setType(log.getType());
        vo.setDescription(log.getDescription());
        vo.setCreatedAt(log.getCreatedAt() != null ? log.getCreatedAt().format(FORMATTER) : null);
        return vo;
    }
}
