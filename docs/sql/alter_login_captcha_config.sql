-- 登录验证码配置表（完整建表，适用于新部署）
CREATE TABLE IF NOT EXISTS `sys_login_captcha_config` (
    `id`                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    `captcha_mode`          VARCHAR(20)  NOT NULL DEFAULT 'DISABLED' COMMENT '验证模式: DISABLED-关闭, LOCAL-本地图形验证码, TENCENT-腾讯云验证码, TURNSTILE-Cloudflare Turnstile验证码',
    `secret_id`             VARCHAR(255) NULL     COMMENT '腾讯云账号SecretId (仅TENCENT模式)',
    `secret_key`            VARCHAR(255) NULL     COMMENT '腾讯云账号SecretKey (仅TENCENT模式)',
    `captcha_app_id`        VARCHAR(50)  NULL     COMMENT '腾讯云验证码应用ID (仅TENCENT模式)',
    `app_secret_key`        VARCHAR(255) NULL     COMMENT '腾讯云验证码应用密钥 (仅TENCENT模式)',
    `turnstile_site_key`    VARCHAR(255) NULL     COMMENT 'Cloudflare Turnstile Site Key (仅TURNSTILE模式)',
    `turnstile_secret_key`  VARCHAR(255) NULL     COMMENT 'Cloudflare Turnstile Secret Key (仅TURNSTILE模式)',
    `enabled`               TINYINT      NOT NULL DEFAULT 0 COMMENT '是否启用: 0-关闭 1-启用',
    `create_time`           DATETIME     DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录验证码配置';

-- ========================================================
-- 增量迁移：移除阿里云字段，新增Cloudflare Turnstile字段
-- 适用于已有数据库（从旧版本升级）
-- ========================================================

-- 1. 删除阿里云相关字段
ALTER TABLE sys_login_captcha_config
  DROP COLUMN ali_access_key_id,
  DROP COLUMN ali_access_key_secret,
  DROP COLUMN ali_scene_id,
  DROP COLUMN ali_prefix,
  DROP COLUMN ali_region;

-- 2. 新增Cloudflare Turnstile字段
ALTER TABLE sys_login_captcha_config
  ADD COLUMN turnstile_site_key   VARCHAR(255) NULL COMMENT 'Cloudflare Turnstile Site Key (仅TURNSTILE模式)' AFTER app_secret_key,
  ADD COLUMN turnstile_secret_key VARCHAR(255) NULL COMMENT 'Cloudflare Turnstile Secret Key (仅TURNSTILE模式)' AFTER turnstile_site_key;

-- 3. 更新captcha_mode字段注释
ALTER TABLE sys_login_captcha_config
  MODIFY COLUMN captcha_mode VARCHAR(20) NOT NULL DEFAULT 'DISABLED' COMMENT '验证模式: DISABLED-关闭, LOCAL-本地图形验证码, TENCENT-腾讯云验证码, TURNSTILE-Cloudflare Turnstile验证码';

-- 4. 如果当前使用的是ALIYUN模式，重置为DISABLED
UPDATE sys_login_captcha_config SET captcha_mode = 'DISABLED' WHERE captcha_mode = 'ALIYUN';
