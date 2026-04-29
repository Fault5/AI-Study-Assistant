package com.example.aistudyassistant.modules.document.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("document_record")
public class DocumentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long subjectId;
    private String fileName;
    private String fileUrl;
    private String contentText;
    private String summary;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
