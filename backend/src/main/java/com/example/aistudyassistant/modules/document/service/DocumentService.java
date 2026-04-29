package com.example.aistudyassistant.modules.document.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.storage.DownloadedFile;
import com.example.aistudyassistant.common.storage.FileStorageService;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.document.dto.DocumentResponse;
import com.example.aistudyassistant.modules.document.entity.DocumentRecord;
import com.example.aistudyassistant.modules.document.mapper.DocumentRecordMapper;
import com.example.aistudyassistant.modules.studyrecord.entity.StudyRecord;
import com.example.aistudyassistant.modules.studyrecord.service.StudyRecordService;
import com.example.aistudyassistant.modules.subject.entity.Subject;
import com.example.aistudyassistant.modules.subject.service.SubjectService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    private static final long MAX_PDF_FILE_SIZE = 10 * 1024 * 1024L;
    private static final int MAX_CONTENT_LENGTH = 50_000;
    private static final int MAX_SUMMARY_CONTENT_LENGTH = 3_000;
    private static final String DOCUMENT_SUMMARY_BIZ_TYPE = "DOCUMENT_SUMMARY";

    private final DocumentRecordMapper documentRecordMapper;
    private final AiClientService aiClientService;
    private final FileStorageService fileStorageService;
    private final SubjectService subjectService;
    private final StudyRecordService studyRecordService;
    private final ObjectMapper objectMapper;

    public DocumentService(DocumentRecordMapper documentRecordMapper,
                           AiClientService aiClientService,
                           FileStorageService fileStorageService,
                           SubjectService subjectService,
                           StudyRecordService studyRecordService,
                           ObjectMapper objectMapper) {
        this.documentRecordMapper = documentRecordMapper;
        this.aiClientService = aiClientService;
        this.fileStorageService = fileStorageService;
        this.subjectService = subjectService;
        this.studyRecordService = studyRecordService;
        this.objectMapper = objectMapper;
    }

    public DocumentResponse upload(Long userId, Long subjectId, MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(400, "文件名不能为空");
        }
        String ext = originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase()
                : "";
        if (!ext.equals(".pdf") && !ext.equals(".txt")) {
            throw new BusinessException(400, "仅支持 PDF 和 TXT 文件");
        }
        if (ext.equals(".pdf") && file.getSize() > MAX_PDF_FILE_SIZE) {
            throw new BusinessException(400, "PDF 文件不能超过 10 MB");
        }

        if (subjectId != null) {
            subjectService.getEnabledById(subjectId);
        }

        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        String fileUrl = fileStorageService.upload("documents", savedName, file);

        String contentText;
        try (DownloadedFile downloadedFile = fileStorageService.downloadAsTempFile(fileUrl)) {
            Path filePath = downloadedFile.getPath();
            if (ext.equals(".pdf")) {
                try (PDDocument doc = Loader.loadPDF(filePath.toFile())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    contentText = stripper.getText(doc);
                }
            } else {
                contentText = Files.readString(filePath, StandardCharsets.UTF_8);
            }
        }
        if (contentText.length() > MAX_CONTENT_LENGTH) {
            contentText = contentText.substring(0, MAX_CONTENT_LENGTH) + "...(内容过长，已截断)";
        }

        DocumentRecord record = new DocumentRecord();
        record.setUserId(userId);
        record.setSubjectId(subjectId);
        record.setFileName(originalFilename);
        record.setFileUrl(fileUrl);
        record.setContentText(contentText);
        documentRecordMapper.insert(record);

        return toResponse(record);
    }

    public List<DocumentResponse> listMine(Long userId) {
        return documentRecordMapper.selectList(
                        new LambdaQueryWrapper<DocumentRecord>()
                                .eq(DocumentRecord::getUserId, userId)
                                .orderByDesc(DocumentRecord::getCreateTime))
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public DocumentResponse summarize(Long userId, Long id) {
        DocumentRecord record = getOwned(userId, id);
        if (record.getContentText() == null || record.getContentText().isEmpty()) {
            throw new BusinessException(400, "文档内容为空，无法生成摘要");
        }
        String textForSummary = record.getContentText().length() > MAX_SUMMARY_CONTENT_LENGTH
                ? record.getContentText().substring(0, MAX_SUMMARY_CONTENT_LENGTH)
                : record.getContentText();
        String prompt = "请对以下文档内容进行简明扼要的中文摘要（300字以内），并尽量点出核心知识点与适合继续追问/练习的主题：\n\n" + textForSummary;
        String summary;
        try {
            summary = aiClientService.chat(prompt);
        } catch (Exception e) {
            log.error("文档摘要生成失败，documentId={}", id, e);
            throw new BusinessException(502, "AI摘要生成失败，请稍后重试");
        }
        record.setSummary(summary);
        documentRecordMapper.updateById(record);
        saveDocumentStudyRecord(record);
        return toResponse(record);
    }

    private void saveDocumentStudyRecord(DocumentRecord record) {
        StudyRecord studyRecord = new StudyRecord();
        studyRecord.setUserId(record.getUserId());
        studyRecord.setBizType(DOCUMENT_SUMMARY_BIZ_TYPE);
        studyRecord.setBizId(record.getId());
        studyRecord.setBizDate(LocalDate.now());
        studyRecord.setActionDesc("文档总结学习");
        studyRecord.setMetadataJson(buildStudyMetadata(record));
        studyRecord.setCreateTime(LocalDateTime.now());
        studyRecordService.save(studyRecord);
    }

    private String buildStudyMetadata(DocumentRecord record) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("documentId", record.getId());
        metadata.put("fileName", record.getFileName());
        metadata.put("source", "document");
        metadata.put("topic", deriveSuggestedTopic(record));
        if (record.getSubjectId() != null) {
            Subject subject = subjectService.getById(record.getSubjectId());
            metadata.put("subjectId", subject.getId());
            metadata.put("subjectName", subject.getName());
        }
        if (StringUtils.hasText(record.getSummary())) {
            metadata.put("summary", record.getSummary().length() > 300 ? record.getSummary().substring(0, 300) : record.getSummary());
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception exception) {
            return null;
        }
    }

    private DocumentRecord getOwned(Long userId, Long id) {
        DocumentRecord record = documentRecordMapper.selectById(id);
        if (record == null) throw new BusinessException(404, "文档不存在");
        if (!userId.equals(record.getUserId())) throw new BusinessException(403, "无权访问该文档");
        return record;
    }

    private DocumentResponse toResponse(DocumentRecord record) {
        DocumentResponse dto = new DocumentResponse();
        dto.setId(record.getId());
        dto.setSubjectId(record.getSubjectId());
        dto.setSubjectName(resolveSubjectName(record.getSubjectId()));
        dto.setFileName(record.getFileName());
        dto.setFileUrl(record.getFileUrl());
        dto.setSummary(record.getSummary());
        dto.setSuggestedTopic(deriveSuggestedTopic(record));
        dto.setCreateTime(record.getCreateTime());
        dto.setHasSummary(record.getSummary() != null && !record.getSummary().isEmpty());
        return dto;
    }

    private String resolveSubjectName(Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        try {
            return subjectService.getById(subjectId).getName();
        } catch (BusinessException exception) {
            return null;
        }
    }

    private String deriveSuggestedTopic(DocumentRecord record) {
        String fileName = record.getFileName();
        if (!StringUtils.hasText(fileName)) {
            return "文档重点";
        }
        int dotIndex = fileName.lastIndexOf('.');
        String stem = dotIndex > 0 ? fileName.substring(0, dotIndex) : fileName;
        stem = stem.replace('_', ' ').replace('-', ' ').trim();
        if (!StringUtils.hasText(stem)) {
            return "文档重点";
        }
        return stem.length() > 40 ? stem.substring(0, 40) + "..." : stem;
    }
}
