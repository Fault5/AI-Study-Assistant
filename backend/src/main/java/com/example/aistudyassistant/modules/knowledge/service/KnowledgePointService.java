package com.example.aistudyassistant.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.knowledge.dto.KnowledgePointSaveRequest;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.mapper.KnowledgePointMapper;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class KnowledgePointService {

    private final KnowledgePointMapper knowledgePointMapper;
    private final SubjectService subjectService;

    public KnowledgePointService(KnowledgePointMapper knowledgePointMapper,
                                 SubjectService subjectService) {
        this.knowledgePointMapper = knowledgePointMapper;
        this.subjectService = subjectService;
    }

    public List<KnowledgePoint> listEnabledBySubjectId(Long subjectId) {
        subjectService.getEnabledById(subjectId);
        return knowledgePointMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, subjectId)
                .eq(KnowledgePoint::getEnabled, 1)
                .orderByAsc(KnowledgePoint::getSortOrder)
                .orderByAsc(KnowledgePoint::getId));
    }

    public List<KnowledgePoint> listAllBySubjectId(Long subjectId) {
        subjectService.getById(subjectId);
        return knowledgePointMapper.selectList(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, subjectId)
                .orderByAsc(KnowledgePoint::getSortOrder)
                .orderByAsc(KnowledgePoint::getId));
    }

    public KnowledgePoint getEnabledById(Long id) {
        KnowledgePoint point = knowledgePointMapper.selectById(id);
        if (point == null || point.getEnabled() == null || point.getEnabled() != 1) {
            throw new BusinessException(404, "知识点不存在或未启用");
        }
        subjectService.getEnabledById(point.getSubjectId());
        return point;
    }

    public KnowledgePoint findBySubjectAndName(Long subjectId, String name) {
        String normalizedName = normalizeName(name);
        if (subjectId == null || !StringUtils.hasText(normalizedName)) {
            return null;
        }
        return knowledgePointMapper.selectOne(new LambdaQueryWrapper<KnowledgePoint>()
                .eq(KnowledgePoint::getSubjectId, subjectId)
                .eq(KnowledgePoint::getName, normalizedName)
                .last("limit 1"));
    }

    @Transactional
    public KnowledgePoint findOrCreate(Long subjectId, String name) {
        Subject subject = subjectService.getById(subjectId);
        String normalizedName = normalizeName(name);
        if (!StringUtils.hasText(normalizedName)) {
            throw new BusinessException(400, "知识点名称不能为空");
        }
        KnowledgePoint existing = findBySubjectAndName(subject.getId(), normalizedName);
        if (existing != null) {
            return existing;
        }
        KnowledgePoint point = new KnowledgePoint();
        point.setSubjectId(subject.getId());
        point.setName(normalizedName);
        point.setDescription("AI问答自动补充");
        point.setSortOrder(0);
        point.setEnabled(1);
        knowledgePointMapper.insert(point);
        return point;
    }

    @Transactional
    public KnowledgePoint create(KnowledgePointSaveRequest request) {
        validateRequest(request, null);
        KnowledgePoint point = new KnowledgePoint();
        apply(point, request);
        knowledgePointMapper.insert(point);
        return point;
    }

    @Transactional
    public KnowledgePoint update(Long id, KnowledgePointSaveRequest request) {
        KnowledgePoint point = knowledgePointMapper.selectById(id);
        if (point == null) {
            throw new BusinessException(404, "知识点不存在");
        }
        validateRequest(request, id);
        apply(point, request);
        knowledgePointMapper.updateById(point);
        return point;
    }

    @Transactional
    public void delete(Long id) {
        KnowledgePoint point = knowledgePointMapper.selectById(id);
        if (point == null) {
            return;
        }
        knowledgePointMapper.deleteById(id);
    }

    private void validateRequest(KnowledgePointSaveRequest request, Long currentId) {
        subjectService.getById(request.getSubjectId());
        String normalizedName = normalizeName(request.getName());
        if (!StringUtils.hasText(normalizedName)) {
            throw new BusinessException(400, "知识点名称不能为空");
        }
        KnowledgePoint existing = findBySubjectAndName(request.getSubjectId(), normalizedName);
        if (existing != null && (currentId == null || !existing.getId().equals(currentId))) {
            throw new BusinessException(400, "同学科下知识点名称已存在");
        }
    }

    private void apply(KnowledgePoint point, KnowledgePointSaveRequest request) {
        point.setSubjectId(request.getSubjectId());
        point.setName(normalizeName(request.getName()));
        point.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        point.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        point.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
    }

    private String normalizeName(String name) {
        return name == null ? null : name.trim();
    }
}
