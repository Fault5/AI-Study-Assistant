package com.example.aistudyassistant.modules.email.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.modules.auth.dto.EmailOtpScene;
import com.example.aistudyassistant.modules.email.entity.SysEmailConfig;
import com.example.aistudyassistant.modules.email.mapper.SysEmailConfigMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

import java.util.Properties;
import java.util.Random;

@Service
public class EmailService {

    private final SysEmailConfigMapper emailConfigMapper;

    public EmailService(SysEmailConfigMapper emailConfigMapper) {
        this.emailConfigMapper = emailConfigMapper;
    }

    public SysEmailConfig getConfig() {
        return emailConfigMapper.selectOne(new LambdaQueryWrapper<SysEmailConfig>()
                .orderByDesc(SysEmailConfig::getId)
                .last("LIMIT 1"));
    }

    public SysEmailConfig saveConfig(SysEmailConfig config) {
        SysEmailConfig existing = getConfig();
        if (existing != null) {
            config.setId(existing.getId());
            emailConfigMapper.updateById(config);
        } else {
            emailConfigMapper.insert(config);
        }
        return getConfig();
    }

    public void sendTestEmail(String toEmail) {
        SysEmailConfig config = getConfig();
        if (config == null) {
            throw new BusinessException(400, "邮件配置不存在，请先保存配置");
        }
        sendEmail(config, toEmail, "AI学习助手 - 测试邮件", "这是一封测试邮件，说明您的邮件配置正确。");
    }

    public void sendTestEmailDirect(SysEmailConfig config, String toEmail) {
        if (config == null || config.getSmtpHost() == null || config.getSmtpHost().isEmpty()) {
            throw new BusinessException(400, "请填写完整的SMTP配置信息");
        }
        if (config.getUsername() == null || config.getUsername().isEmpty()) {
            throw new BusinessException(400, "请填写用户名（邮箱）");
        }
        sendEmail(config, toEmail, "AI学习助手 - 测试邮件", "这是一封测试邮件，说明您的邮件配置正确。");
    }

    public void sendOtp(String toEmail, String otp, EmailOtpScene scene) {
        SysEmailConfig config = getConfig();
        if (config == null || config.getEnabled() == null || config.getEnabled() != 1) {
            throw new BusinessException(400, "邮件验证未启用");
        }

        String subject;
        String body;
        switch (scene) {
            case REGISTER -> {
                subject = "AI学习助手 - 注册验证码";
                body = "您的注册验证码是：" + otp + "，5分钟内有效。";
            }
            case LOGIN -> {
                subject = "AI学习助手 - 登录验证码";
                body = "您的登录验证码是：" + otp + "，5分钟内有效。";
            }
            case RESET_PASSWORD -> {
                subject = "AI学习助手 - 找回密码验证码";
                body = "您的找回密码验证码是：" + otp + "，5分钟内有效。";
            }
            default -> throw new BusinessException(400, "不支持的验证码场景");
        }

        sendEmail(config, toEmail, subject, body);
    }

    private void sendEmail(SysEmailConfig config, String to, String subject, String text) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.getSmtpHost());
        sender.setPort(config.getSmtpPort() != null ? config.getSmtpPort() : 587);
        sender.setUsername(config.getUsername());
        sender.setPassword(config.getPassword());
        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.debug", "false");
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(config.getUsername());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            sender.send(message);
        } catch (Exception e) {
            throw new BusinessException(500, "邮件发送失败：" + e.getMessage());
        }
    }

    public String generateOtp() {
        return String.format("%06d", new Random().nextInt(1000000));
    }

    public boolean isEmailVerificationEnabled() {
        SysEmailConfig config = getConfig();
        return config != null && config.getEnabled() != null && config.getEnabled() == 1;
    }

    public void sendReminderEmail(String toEmail, String title, String content) {
        SysEmailConfig config = getConfig();
        if (config == null || config.getEnabled() == null || config.getEnabled() != 1) {
            return;
        }
        String body = "亲爱的用户：\n\n" + content + "\n\n请及时登录AI学习助手进行复习。\n\n祝学习进步！";
        sendEmail(config, toEmail, "AI学习助手 - " + title, body);
    }
}
