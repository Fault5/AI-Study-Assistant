package com.example.aistudyassistant.modules.points.service;

import com.example.aistudyassistant.modules.points.dto.PointLogVO;
import com.example.aistudyassistant.modules.points.dto.PointsVO;

import java.util.List;

public interface PointsService {
    PointsVO getPointsInfo(Long userId);

    List<PointLogVO> getPointLogs(Long userId, int page, int size);

    void addPoints(Long userId, Integer points, String type, Long bizId, String description);

    void deductPoints(Long userId, Integer points, String type, Long bizId, String description);

    void checkAndUpdateLevel(Long userId);
}
