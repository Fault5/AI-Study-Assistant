package com.example.aistudyassistant.modules.subject.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.exercise.entity.ExerciseRecord;
import com.example.aistudyassistant.modules.exercise.mapper.ExerciseRecordMapper;
import com.example.aistudyassistant.modules.qa.entity.QaMessage;
import com.example.aistudyassistant.modules.qa.entity.QaRecord;
import com.example.aistudyassistant.modules.qa.entity.QaSession;
import com.example.aistudyassistant.modules.qa.mapper.QaMessageMapper;
import com.example.aistudyassistant.modules.qa.mapper.QaRecordMapper;
import com.example.aistudyassistant.modules.qa.mapper.QaSessionMapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.mapper.StudyRecordMapper;
import com.example.aistudyassistant.modules.subject.dto.SubjectSaveRequest;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.mapper.SubjectMapper;
import com.example.aistudyassistant.modules.wrongquestion.entity.WrongQuestion;
import com.example.aistudyassistant.modules.wrongquestion.mapper.WrongQuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class SubjectService {

    private final SubjectMapper subjectMapper;
    private final QaSessionMapper qaSessionMapper;
    private final QaMessageMapper qaMessageMapper;
    private final QaRecordMapper qaRecordMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final ExerciseRecordMapper exerciseRecordMapper;
    private final WrongQuestionMapper wrongQuestionMapper;

    public SubjectService(SubjectMapper subjectMapper,
                          QaSessionMapper qaSessionMapper,
                          QaMessageMapper qaMessageMapper,
                          QaRecordMapper qaRecordMapper,
                          StudyRecordMapper studyRecordMapper,
                          ExerciseRecordMapper exerciseRecordMapper,
                          WrongQuestionMapper wrongQuestionMapper) {
        this.subjectMapper = subjectMapper;
        this.qaSessionMapper = qaSessionMapper;
        this.qaMessageMapper = qaMessageMapper;
        this.qaRecordMapper = qaRecordMapper;
        this.studyRecordMapper = studyRecordMapper;
        this.exerciseRecordMapper = exerciseRecordMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
    }

    public List<Subject> listEnabled() {
        return subjectMapper.selectList(new LambdaQueryWrapper<Subject>()
                .eq(Subject::getEnabled, 1)
                .orderByAsc(Subject::getSortOrder)
                .orderByAsc(Subject::getId));
    }

    public List<Subject> listAll() {
        return subjectMapper.selectList(new LambdaQueryWrapper<Subject>()
                .orderByAsc(Subject::getSortOrder)
                .orderByAsc(Subject::getId));
    }

    public Subject getEnabledById(Long id) {
        Subject subject = subjectMapper.selectById(id);
        if (subject == null || subject.getEnabled() == null || subject.getEnabled() != 1) {
            throw new BusinessException(404, "学科不存在或未启用");
        }
        return subject;
    }

    public Subject getById(Long id) {
        Subject subject = subjectMapper.selectById(id);
        if (subject == null) {
            throw new BusinessException(404, "学科不存在");
        }
        return subject;
    }

    public Subject findByName(String name) {
        String normalizedName = normalizeName(name);
        if (!StringUtils.hasText(normalizedName)) {
            return null;
        }
        return subjectMapper.selectOne(new LambdaQueryWrapper<Subject>()
                .eq(Subject::getName, normalizedName)
                .last("limit 1"));
    }

    @Transactional
    public Subject findOrCreate(String name) {
        String normalizedName = normalizeName(name);
        if (!StringUtils.hasText(normalizedName)) {
            throw new BusinessException(400, "学科名称不能为空");
        }
        Subject existing = findByName(normalizedName);
        if (existing != null) {
            return existing;
        }
        Subject subject = new Subject();
        subject.setName(normalizedName);
        subject.setDescription("AI问答自动补充");
        subject.setSortOrder(0);
        subject.setEnabled(1);
        subjectMapper.insert(subject);
        return subject;
    }

    @Transactional
    public Subject create(SubjectSaveRequest request) {
        validateSaveRequest(request, null);
        Subject subject = new Subject();
        applySaveRequest(subject, request);
        subjectMapper.insert(subject);
        return subject;
    }

    @Transactional
    public Subject update(Long id, SubjectSaveRequest request) {
        Subject subject = getById(id);
        validateSaveRequest(request, id);
        applySaveRequest(subject, request);
        subjectMapper.updateById(subject);
        return subject;
    }

    @Transactional
    public void delete(Long id) {
        Subject subject = getById(id);
        if (isReferenced(id)) {
            throw new BusinessException(400, "学科“" + subject.getName() + "”已被引用，暂不允许删除");
        }
        subjectMapper.deleteById(id);
    }

    private void validateSaveRequest(SubjectSaveRequest request, Long currentId) {
        if (request == null) {
            throw new BusinessException("请求不能为空");
        }
        String normalizedName = normalizeName(request.getName());
        if (!StringUtils.hasText(normalizedName)) {
            throw new BusinessException("学科名称不能为空");
        }
        if (request.getEnabled() == null || (request.getEnabled() != 0 && request.getEnabled() != 1)) {
            throw new BusinessException("启用状态只能为0或1");
        }
        if (request.getSortOrder() == null) {
            throw new BusinessException("排序不能为空");
        }
        Subject existing = findByName(normalizedName);
        if (existing != null && (currentId == null || !existing.getId().equals(currentId))) {
            throw new BusinessException(400, "学科名称已存在");
        }
    }

    private void applySaveRequest(Subject subject, SubjectSaveRequest request) {
        subject.setName(normalizeName(request.getName()));
        subject.setDescription(StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null);
        subject.setSortOrder(request.getSortOrder());
        subject.setEnabled(request.getEnabled());
    }

    private String normalizeName(String name) {
        return name == null ? null : name.trim();
    }

    private boolean isReferenced(Long subjectId) {
        return hasQaSessionReference(subjectId)
                || hasQaMessageReference(subjectId)
                || hasQaRecordReference(subjectId)
                || hasStudyRecordReference(subjectId)
                || hasExerciseRecordReference(subjectId)
                || hasWrongQuestionReference(subjectId);
    }

    private boolean hasQaSessionReference(Long subjectId) {
        Long count = qaSessionMapper.selectCount(new LambdaQueryWrapper<QaSession>().eq(QaSession::getSubjectId, subjectId));
        return count != null && count > 0;
    }

    private boolean hasQaMessageReference(Long subjectId) {
        Long count = qaMessageMapper.selectCount(new LambdaQueryWrapper<QaMessage>().eq(QaMessage::getSubjectId, subjectId));
        return count != null && count > 0;
    }

    private boolean hasQaRecordReference(Long subjectId) {
        Long count = qaRecordMapper.selectCount(new LambdaQueryWrapper<QaRecord>().eq(QaRecord::getSubjectId, subjectId));
        return count != null && count > 0;
    }

    private boolean hasStudyRecordReference(Long subjectId) {
        Long count = studyRecordMapper.selectCount(new LambdaQueryWrapper<StudyRecord>().like(StudyRecord::getMetadataJson, "\"subjectId\":" + subjectId));
        return count != null && count > 0;
    }

    private boolean hasExerciseRecordReference(Long subjectId) {
        Long count = exerciseRecordMapper.selectCount(new LambdaQueryWrapper<ExerciseRecord>().eq(ExerciseRecord::getSubjectId, subjectId));
        return count != null && count > 0;
    }

    private boolean hasWrongQuestionReference(Long subjectId) {
        Long count = wrongQuestionMapper.selectCount(new LambdaQueryWrapper<WrongQuestion>().eq(WrongQuestion::getSubjectId, subjectId));
        return count != null && count > 0;
    }
}
