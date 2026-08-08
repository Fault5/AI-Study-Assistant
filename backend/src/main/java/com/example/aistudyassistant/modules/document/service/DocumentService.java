package com.example.aistudyassistant.modules.document.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.storage.DownloadedFile;
import com.example.aistudyassistant.common.storage.FileStorageService;
import com.example.aistudyassistant.modules.ai.service.AiClientService;
import com.example.aistudyassistant.modules.document.dto.DocumentResponse;
import com.example.aistudyassistant.modules.document.entity.DocumentRecord;
import com.example.aistudyassistant.modules.document.mapper.DocumentRecordMapper;
import com.example.aistudyassistant.modules.rag.dto.DocumentChunkResult;
import com.example.aistudyassistant.modules.rag.service.DocumentIndexingService;
import com.example.aistudyassistant.modules.rag.service.DocumentRetrievalService;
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
import org.springframework.transaction.annotation.Transactional;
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
    private static final long MAX_TXT_FILE_SIZE = 10 * 1024 * 1024;
    private static final int MAX_CONTENT_LENGTH = 50_000;
    private static final int MAX_SUMMARY_CONTENT_LENGTH = 3_000;
    private static final String DOCUMENT_SUMMARY_BIZ_TYPE = "DOCUMENT_SUMMARY";

    private final DocumentRecordMapper documentRecordMapper;
    private final AiClientService aiClientService;
    private final FileStorageService fileStorageService;
    private final SubjectService subjectService;
    private final StudyRecordService studyRecordService;
    private final ObjectMapper objectMapper;
    private final DocumentIndexingService documentIndexingService;
    private final DocumentRetrievalService documentRetrievalService;

    public DocumentService(DocumentRecordMapper documentRecordMapper,
                           AiClientService aiClientService,
                           FileStorageService fileStorageService,
                           SubjectService subjectService,
                           StudyRecordService studyRecordService,
                           ObjectMapper objectMapper,
                           DocumentIndexingService documentIndexingService,
                           DocumentRetrievalService documentRetrievalService) {
        this.documentRecordMapper = documentRecordMapper;
        this.aiClientService = aiClientService;
        this.fileStorageService = fileStorageService;
        this.subjectService = subjectService;
        this.studyRecordService = studyRecordService;
        this.objectMapper = objectMapper;
        this.documentIndexingService = documentIndexingService;
        this.documentRetrievalService = documentRetrievalService;
    }

    @Transactional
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
        } else if (ext.equals(".txt")) {
            if (file.getSize() > MAX_TXT_FILE_SIZE) {
                throw new BusinessException("TXT 文件不能超过 10 MB");
            }
        }

        // MIME 类型验证
        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.equals("application/pdf")
                && !contentType.equals("text/plain")) {
            throw new BusinessException(400, "不支持的文件类型，仅接受 PDF 和 TXT");
        }

        if (subjectId != null) {
            subjectService.getEnabledById(subjectId);
        }

        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        String fileUrl = fileStorageService.upload("documents", savedName, file);

        try {
            String contentText;
            try (DownloadedFile downloadedFile = fileStorageService.downloadAsTempFile(fileUrl)) {
                Path filePath = downloadedFile.getPath();
                if (ext.equals(".pdf")) {
                    try (PDDocument doc = Loader.loadPDF(filePath.toFile())) {
                        PDFTextStripper stripper = new PDFTextStripper();
                        contentText = stripper.getText(doc);
                    }
                    // 扫描版 PDF 检测：文本内容为空或过短，提示用户
                    if (contentText == null || contentText.isBlank()) {
                        throw new BusinessException(400, "该 PDF 为扫描版或图片型文件，无法提取文本内容，请使用文字版 PDF");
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

            indexForRetrievalBestEffort(record);

            return toResponse(record);
        } catch (Exception e) {
            // DB insert 或文本提取失败时，补偿删除已上传的文件
            try {
                fileStorageService.delete(fileUrl);
            } catch (Exception deleteEx) {
                log.warn("补偿删除文件失败，fileUrl={}", fileUrl, deleteEx);
            }
            throw e;
        }
    }

    public List<DocumentResponse> listMine(Long userId) {
        return documentRecordMapper.selectList(
                        new LambdaQueryWrapper<DocumentRecord>()
                                .eq(DocumentRecord::getUserId, userId)
                                .orderByDesc(DocumentRecord::getCreateTime))
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public void delete(Long userId, Long id) {
        DocumentRecord record = getOwned(userId, id);
        fileStorageService.delete(record.getFileUrl());
        documentRecordMapper.deleteById(id);
        removeFromIndexBestEffort(userId, id);
    }

    public String askAboutDocument(Long userId, Long documentId, String question) {
        DocumentRecord record = getOwned(userId, documentId);
        if (record.getContentText() == null || record.getContentText().isEmpty()) {
            throw new BusinessException(400, "文档内容为空，无法问答");
        }
        if (!StringUtils.hasText(question)) {
            throw new BusinessException(400, "问题不能为空");
        }
        String prompt = buildRagPrompt(userId, documentId, record, question);
        try {
            return aiClientService.chat(prompt);
        } catch (Exception e) {
            log.error("文档问答失败，documentId={}", documentId, e);
            throw new BusinessException(502, "AI问答失败，请稍后重试");
        }
    }

    /**
     * 优先走 RAG 检索：只把与问题最相关的片段送进提示词，而不是不管问题是什么都塞入
     * 文档开头的固定 3000 字。检索不可用（未配置 embedding 模型）或检索结果为空
     * （文档尚未索引、或问题与文档内容确实无关）时，回退到旧的全文截断方式，
     * 保证这个功能在任何配置状态下都能正常回答，不因为 RAG 未启用而报错。
     */
    private String buildRagPrompt(Long userId, Long documentId, DocumentRecord record, String question) {
        List<DocumentChunkResult> chunks = retrieveChunksBestEffort(userId, documentId, question);
        if (!chunks.isEmpty()) {
            StringBuilder builder = new StringBuilder("以下是从学习文档《")
                    .append(record.getFileName())
                    .append("》中检索到的、与用户问题最相关的片段：\n\n");
            for (int i = 0; i < chunks.size(); i++) {
                builder.append("【片段").append(i + 1).append("】\n").append(chunks.get(i).getChunkText()).append("\n\n");
            }
            builder.append("用户提问：").append(question)
                    .append("\n\n请基于以上片段回答用户的问题。如果片段中没有相关信息，请说明，不要编造。");
            return builder.toString();
        }

        String contextText = record.getContentText().length() > MAX_SUMMARY_CONTENT_LENGTH
                ? record.getContentText().substring(0, MAX_SUMMARY_CONTENT_LENGTH)
                : record.getContentText();
        return "以下是学习文档《" + record.getFileName() + "》的内容：\n\n"
                + contextText
                + "\n\n用户提问：" + question
                + "\n\n请基于文档内容回答用户的问题。如果文档中没有相关信息，请说明。";
    }

    private List<DocumentChunkResult> retrieveChunksBestEffort(Long userId, Long documentId, String question) {
        try {
            return documentRetrievalService.search(userId, question, documentId, null);
        } catch (BusinessException e) {
            log.debug("RAG 检索不可用，回退到全文截断：{}", e.getMessage());
            return List.of();
        } catch (Exception e) {
            log.warn("RAG 检索失败，回退到全文截断，documentId={}", documentId, e);
            return List.of();
        }
    }

    private void indexForRetrievalBestEffort(DocumentRecord record) {
        try {
            documentIndexingService.indexDocument(record);
        } catch (BusinessException e) {
            log.debug("跳过文档索引（RAG 未配置）：{}", e.getMessage());
        } catch (Exception e) {
            log.warn("文档索引失败，不影响上传结果，documentId={}", record.getId(), e);
        }
    }

    private void removeFromIndexBestEffort(Long userId, Long documentId) {
        try {
            documentIndexingService.removeDocument(userId, documentId);
        } catch (BusinessException e) {
            log.debug("跳过索引清理（RAG 未配置）：{}", e.getMessage());
        } catch (Exception e) {
            log.warn("清理文档索引失败，不影响删除结果，documentId={}", documentId, e);
        }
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
            try {
                Subject subject = subjectService.getById(record.getSubjectId());
                if (subject != null) {
                    metadata.put("subjectId", subject.getId());
                    metadata.put("subjectName", subject.getName());
                }
            } catch (BusinessException ignored) {
                // 学科可能已被禁用或删除，跳过
            }
        }
        if (StringUtils.hasText(record.getSummary())) {
            metadata.put("summary", record.getSummary().length() > 300 ? record.getSummary().substring(0, 300) : record.getSummary());
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception exception) {
            log.warn("学习元数据构建失败", exception);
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
