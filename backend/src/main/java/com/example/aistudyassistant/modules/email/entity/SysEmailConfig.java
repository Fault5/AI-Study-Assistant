package com.example.aistudyassistant.modules.email.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_email_config")
public class SysEmailConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String smtpHost;
    private Integer smtpPort;
    private String username;
    private String password;
    private String fromName;
    private Integer enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
