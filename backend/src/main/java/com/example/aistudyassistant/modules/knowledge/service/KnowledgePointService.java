package com.example.aistudyassistant.modules.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.ai.service.AiJsonParser;
import com.example.aistudyassistant.modules.knowledge.dto.KnowledgePointSaveRequest;
import com.example.aistudyassistant.modules.knowledge.entity.KnowledgePoint;
import com.example.aistudyassistant.modules.knowledge.mapper.KnowledgePointMapper;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgePointService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgePointService.class);

    private final KnowledgePointMapper knowledgePointMapper;
    private final SubjectService subjectService;
    private final ObjectMapper objectMapper;
    private final AiClientService aiClientService;
    private final AiJsonParser aiJsonParser;

    public KnowledgePointService(KnowledgePointMapper knowledgePointMapper,
                                 SubjectService subjectService,
                                 ObjectMapper objectMapper,
                                 AiClientService aiClientService,
                                 AiJsonParser aiJsonParser) {
        this.knowledgePointMapper = knowledgePointMapper;
        this.subjectService = subjectService;
        this.objectMapper = objectMapper;
        this.aiClientService = aiClientService;
        this.aiJsonParser = aiJsonParser;
    }

    /**
     * 将 AI 出题时产生的自由文本 {@code topicText} 解析为规范化的 {@link KnowledgePoint}。
     *
     * <p>匹配优先级：
     * <ol>
     *   <li>精确名称匹配（忽略首尾空格）</li>
     *   <li>别名列表匹配（{@code alias_json} 中任意一项与 topicText 相等）</li>
     *   <li>均不命中时新建一个 KP，并将 topicText 作为 name，同时把原始文本写进别名
     *       以便下次同样的文本直接命中第 1 级</li>
     * </ol>
     *
     * <p>此方法不跑 AI 语义对齐（那是 P1 才需要的能力），只依赖字符串匹配。
     * 已知的表述变体通过 admin 手动维护 {@code alias_json} 字段收敛。
     *
     * <p>不加 {@code @Transactional}：新建分支只有单条 insert，本身原子；且并发命中
     * "均不命中"时依赖 {@code uk_subject_name} 唯一索引兜底，捕获冲突后重查返回已有记录。
     *
     * @param subjectId 学科 ID，用于限定匹配范围
     * @param topicText AI 出题时填写的知识点文本，可能与 KP 名称表述不一致
     * @return 匹配或新建的 KP；topicText 为空时返回 null
     */
    public KnowledgePoint resolveByText(Long subjectId, String topicText) {
        if (subjectId == null || !StringUtils.hasText(topicText)) {
            return null;
        }
        String normalized = topicText.trim();
        // 排除掉"错题重做"这个历史遗留的假知识点
        if ("错题重做".equals(normalized)) {
            return null;
        }

        // 1. 精确名称匹配
        KnowledgePoint exact = findBySubjectAndName(subjectId, normalized);
        if (exact != null) {
            return exact;
        }

        // 2. 别名匹配：遍历该学科下有 alias_json 的 KP
        List<KnowledgePoint> kpsWithAlias = knowledgePointMapper.selectList(
                new LambdaQueryWrapper<KnowledgePoint>()
                        .eq(KnowledgePoint::getSubjectId, subjectId)
                        .eq(KnowledgePoint::getEnabled, 1)
                        .isNotNull(KnowledgePoint::getAliasJson));
        for (KnowledgePoint kp : kpsWithAlias) {
            if (matchesAlias(kp.getAliasJson(), normalized)) {
                return kp;
            }
        }

        // 3. 均不命中：新建 KP，把 topicText 本身写进 alias_json 以便下次精确命中
        KnowledgePoint newKp = new KnowledgePoint();
        newKp.setSubjectId(subjectId);
        newKp.setName(normalized);
        newKp.setEnabled(1);
        newKp.setSortOrder(0);
        try {
            List<String> aliases = new ArrayList<>();
            aliases.add(normalized);
            newKp.setAliasJson(objectMapper.writeValueAsString(aliases));
        } catch (Exception e) {
            log.warn("序列化别名失败，跳过: {}", e.getMessage());
        }
        try {
            knowledgePointMapper.insert(newKp);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发下另一请求已创建同名知识点：重查返回已有记录
            KnowledgePoint concurrent = findBySubjectAndName(subjectId, normalized);
            if (concurrent != null) {
                return concurrent;
            }
            throw e;
        }
        log.debug("resolveByText: 新建知识点 id={} name={} subjectId={}", newKp.getId(), normalized, subjectId);
        return newKp;
    }

    /**
     * 将 {@code alias} 追加到指定 KP 的 {@code alias_json} 列表。
     * 管理员可通过此方法手动收敛 AI 表述变体。
     */
    @Transactional
    public void addAlias(Long kpId, String alias) {
        KnowledgePoint kp = knowledgePointMapper.selectById(kpId);
        if (kp == null || !StringUtils.hasText(alias)) {
            return;
        }
        List<String> aliases = parseAliases(kp.getAliasJson());
        String normalized = alias.trim();
        if (!aliases.contains(normalized)) {
            aliases.add(normalized);
            try {
                kp.setAliasJson(objectMapper.writeValueAsString(aliases));
                knowledgePointMapper.updateById(kp);
            } catch (Exception e) {
                log.warn("更新别名失败: {}", e.getMessage());
            }
        }
    }

    private boolean matchesAlias(String aliasJson, String text) {
        for (String alias : parseAliases(aliasJson)) {
            if (alias.equalsIgnoreCase(text)) {
                return true;
            }
        }
        return false;
    }

    private List<String> parseAliases(String aliasJson) {
        if (!StringUtils.hasText(aliasJson)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(aliasJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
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
        try {
            knowledgePointMapper.insert(point);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 并发下另一请求已创建同名知识点：重查返回已有记录
            KnowledgePoint concurrent = findBySubjectAndName(subject.getId(), normalizedName);
            if (concurrent != null) {
                return concurrent;
            }
            throw e;
        }
        return point;
    }

    /**
     * 让 AI 为该学科生成常见核心知识点并批量入库（与已有知识点按名称去重）。
     * 解决"科目下没有任何知识点，每日计划/出题无从下手"的问题。
     *
     * <p>不加 {@code @Transactional}：AI 调用可能耗时较长（最长 120s），不应占用数据库连接；
     * 入库部分逐条 insert 本身原子，并发同名插入由 {@code uk_subject_name} 唯一索引兜底。
     *
     * @return 本次实际新建的知识点列表
     */
    public List<KnowledgePoint> generateWithAi(Long subjectId) {
        Subject subject = subjectService.getById(subjectId);
        if (subject == null) {
            throw new BusinessException(404, "学科不存在");
        }
        // AI 调用放在事务/连接占用之外
        String raw = aiClientService.generateKnowledgePoints(subject.getName());
        List<String> names = parsePoints(raw);

        int sortOrder = listAllBySubjectId(subjectId).stream()
                .mapToInt(kp -> kp.getSortOrder() == null ? 0 : kp.getSortOrder())
                .max().orElse(0);
        List<KnowledgePoint> created = new ArrayList<>();
        for (String name : names) {
            String normalized = name.trim();
            if (!StringUtils.hasText(normalized) || findBySubjectAndName(subjectId, normalized) != null) {
                continue;
            }
            KnowledgePoint point = new KnowledgePoint();
            point.setSubjectId(subjectId);
            point.setName(normalized);
            point.setDescription("AI自动生成");
            point.setExamWeight(BigDecimal.ONE);
            point.setSortOrder(++sortOrder);
            point.setEnabled(1);
            try {
                knowledgePointMapper.insert(point);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                // 并发下另一请求已插入同名知识点：跳过
                continue;
            }
            created.add(point);
        }
        log.info("AI 为学科 {}（{}）生成知识点 {} 个，实际新增 {}", subjectId, subject.getName(), names.size(), created.size());
        return created;
    }

    /**
     * 解析 AI 返回的知识点列表，兼容 {@code {"points":[...]}} 与纯数组两种结构。
     */
    private List<String> parsePoints(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException(500, "AI 未返回知识点内容");
        }
        try {
            JsonNode node = objectMapper.readTree(aiJsonParser.extractJson(raw));
            JsonNode points = node.isArray() ? node : node.get("points");
            if (points == null || !points.isArray()) {
                throw new BusinessException(500, "AI 返回的知识点格式不正确");
            }
            List<String> result = new ArrayList<>();
            for (JsonNode item : points) {
                if (item.isTextual() && StringUtils.hasText(item.asText())) {
                    result.add(item.asText().trim());
                }
            }
            if (result.isEmpty()) {
                throw new BusinessException(500, "AI 未生成任何知识点");
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("AI 知识点解析失败: {}", e.getMessage());
            throw new BusinessException(500, "AI 知识点解析失败，请重试");
        }
    }

    @Transactional
    public KnowledgePoint create(KnowledgePointSaveRequest request) {
        validateRequest(request, null);
        KnowledgePoint point = new KnowledgePoint();
        apply(point, request);
        try {
            knowledgePointMapper.insert(point);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 校验是 check-then-act，并发下仍可能撞唯一索引 uk_subject_name
            throw new BusinessException(400, "同学科下知识点名称已存在");
        }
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
        try {
            knowledgePointMapper.updateById(point);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BusinessException(400, "同学科下知识点名称已存在");
        }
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
