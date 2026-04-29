-- 为 study_summary 表新增字段（在已有数据库上执行）
ALTER TABLE study_summary
  ADD COLUMN subject_activities_json TEXT         AFTER summary_content,
  ADD COLUMN focus_topics_json       TEXT         AFTER subject_activities_json,
  ADD COLUMN exercise_session_count  INT          NOT NULL DEFAULT 0 AFTER focus_topics_json,
  ADD COLUMN exercise_total_questions INT         NOT NULL DEFAULT 0 AFTER exercise_session_count,
  ADD COLUMN exercise_correct_count  INT          NOT NULL DEFAULT 0 AFTER exercise_total_questions,
  ADD COLUMN is_auto_generated       TINYINT      NOT NULL DEFAULT 0 AFTER exercise_correct_count,
  ADD INDEX  idx_user_period (user_id, period_type, start_date);

-- 为 sys_user 表新增 avatar_url 字段（在已有数据库上执行）
ALTER TABLE sys_user
  ADD COLUMN avatar_url VARCHAR(500) NULL AFTER nickname;

-- 为 wrong_question 表新增 question_type 字段（在已有数据库上执行）
ALTER TABLE wrong_question
  ADD COLUMN question_type VARCHAR(20) NULL AFTER subject_name;

-- 为 wrong_question 表新增 stem_md5（去重键）和 wrong_count（错误次数）字段
ALTER TABLE wrong_question
  ADD COLUMN stem_md5   VARCHAR(32) NOT NULL DEFAULT '' AFTER question_type,
  ADD COLUMN wrong_count INT        NOT NULL DEFAULT 1  AFTER mastered;

-- 回填已有数据的 stem_md5（以 user_id + question_stem 的 MD5 作为去重键）
UPDATE wrong_question SET stem_md5 = MD5(CONCAT(user_id, ':', question_stem));

-- 删除重复记录：保留 id 最小（最早）的一条，其余删除
DELETE wq FROM wrong_question wq
INNER JOIN (
  SELECT MIN(id) AS min_id, user_id, stem_md5
  FROM wrong_question
  GROUP BY user_id, stem_md5
  HAVING COUNT(*) > 1
) dup ON wq.user_id = dup.user_id AND wq.stem_md5 = dup.stem_md5 AND wq.id != dup.min_id;

-- 添加唯一索引，保证同一用户不重复录入相同题目
ALTER TABLE wrong_question
  ADD UNIQUE KEY uk_user_stem (user_id, stem_md5);

-- 为 wrong_question 表新增间隔重复字段（在已有数据库上执行）
ALTER TABLE wrong_question ADD COLUMN IF NOT EXISTS review_count INT NOT NULL DEFAULT 0 COMMENT '已复习次数';
ALTER TABLE wrong_question ADD COLUMN IF NOT EXISTS next_review_date DATE COMMENT '下次复习日期';

-- 新增 document_record 表（文档上传解析功能）
CREATE TABLE IF NOT EXISTS document_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    subject_id BIGINT,
    file_name VARCHAR(255) NOT NULL,
    content_text LONGTEXT,
    summary TEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
);

-- 新增 sys_email_config 表（邮件配置功能）
CREATE TABLE IF NOT EXISTS sys_email_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    smtp_host VARCHAR(255) NOT NULL,
    smtp_port INT NOT NULL DEFAULT 587,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    from_name VARCHAR(100) NOT NULL DEFAULT 'AI学习助手',
    enabled TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Ϊ sys_user.email ����Ψһ���������� NULL���ǿ�Ψһ��
CREATE UNIQUE INDEX uk_sys_user_email ON sys_user(email);
