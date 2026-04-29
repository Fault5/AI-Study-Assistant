SET NAMES utf8mb4;

DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS qa_message;
DROP TABLE IF EXISTS qa_session;
DROP TABLE IF EXISTS subject;
DROP TABLE IF EXISTS qa_record;
DROP TABLE IF EXISTS exercise_record;
DROP TABLE IF EXISTS exercise_question;
DROP TABLE IF EXISTS wrong_question;
DROP TABLE IF EXISTS study_summary;
DROP TABLE IF EXISTS study_record;
DROP TABLE IF EXISTS ai_model_config;
DROP TABLE IF EXISTS ai_prompt_template;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS learning_goal;
DROP TABLE IF EXISTS study_session;
DROP TABLE IF EXISTS knowledge_point;
DROP TABLE IF EXISTS class_post;
DROP TABLE IF EXISTS class_challenge;
DROP TABLE IF EXISTS class_challenge_submission;

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50) NOT NULL,
    avatar_url VARCHAR(500) NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_user_email (email)
);

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id)
);

CREATE TABLE subject (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE ai_model_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    base_url VARCHAR(255) NOT NULL,
    api_key VARCHAR(255) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    temperature DECIMAL(4,2) NOT NULL DEFAULT 0.70,
    max_tokens INT NOT NULL DEFAULT 2048,
    enabled TINYINT NOT NULL DEFAULT 0,
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE ai_prompt_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    biz_type VARCHAR(50) NOT NULL,
    prompt_content TEXT NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE qa_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    subject_id BIGINT,
    question TEXT NOT NULL,
    answer TEXT,
    model_name VARCHAR(100),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE qa_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    subject_id BIGINT,
    subject_source VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN',
    title VARCHAR(255),
    last_message_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE qa_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    model_name VARCHAR(100),
    subject_id BIGINT,
    subject_source VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE exercise_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    paper_id BIGINT COMMENT '同一次提交批次的标识，值为该批次第一条记录的id',
    user_id BIGINT NOT NULL,
    subject_id BIGINT,
    subject_name VARCHAR(100),
    topic VARCHAR(255),
    question_type VARCHAR(50),
    difficulty VARCHAR(30),
    question_index INT,
    question_stem TEXT NOT NULL,
    options_json JSON,
    correct_answer TEXT,
    user_answer TEXT,
    is_correct TINYINT NOT NULL DEFAULT 0,
    analysis TEXT,
    score INT,
    evaluation_comment TEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE wrong_question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    subject_id BIGINT,
    subject_name VARCHAR(100),
    question_type VARCHAR(20),
    stem_md5 VARCHAR(32) NOT NULL DEFAULT '' COMMENT '题干去重键：MD5(userId:questionStem)',
    question_stem TEXT NOT NULL,
    user_answer TEXT,
    correct_answer TEXT,
    analysis TEXT,
    mastered TINYINT NOT NULL DEFAULT 0,
    wrong_count INT NOT NULL DEFAULT 1 COMMENT '累计错误次数',
    review_count INT NOT NULL DEFAULT 0 COMMENT '已复习次数',
    next_review_date DATE COMMENT '下次复习日期',
    source_exercise_id BIGINT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_stem (user_id, stem_md5)
);

CREATE TABLE study_summary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    period_type VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    summary_content TEXT,
    subject_activities_json TEXT,
    focus_topics_json TEXT,
    exercise_session_count INT NOT NULL DEFAULT 0,
    exercise_total_questions INT NOT NULL DEFAULT 0,
    exercise_correct_count INT NOT NULL DEFAULT 0,
    is_auto_generated TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_period (user_id, period_type, start_date)
);

CREATE TABLE study_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    biz_type VARCHAR(30) NOT NULL,
    biz_id BIGINT,
    biz_date DATE,
    action_desc VARCHAR(255) NOT NULL,
    duration_minutes INT,
    metadata_json JSON,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_study_record_daily_login (user_id, biz_type, biz_date)
);

CREATE TABLE operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    module_name VARCHAR(50) NOT NULL,
    operation_type VARCHAR(50) NOT NULL,
    operation_desc VARCHAR(255),
    request_path VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE learning_goal (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    weekly_exercise_target INT NOT NULL DEFAULT 10,
    weekly_study_minutes_target INT NOT NULL DEFAULT 300,
    note VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_learning_goal_user (user_id)
);

CREATE TABLE study_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    biz_type VARCHAR(30) NOT NULL,
    biz_id BIGINT,
    action_desc VARCHAR(255) NOT NULL,
    start_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time DATETIME,
    duration_minutes INT,
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0进行中 1已结束',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_study_session_user (user_id),
    INDEX idx_study_session_status (status)
);

CREATE TABLE knowledge_point (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    subject_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_subject_name (subject_id, name),
    INDEX idx_knowledge_subject (subject_id)
);

CREATE TABLE class_post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    content TEXT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_class_post_class (class_id),
    INDEX idx_class_post_user (user_id)
);

CREATE TABLE class_challenge (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    creator_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    deadline DATE NOT NULL,
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1进行中 0关闭',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_class_challenge_class (class_id)
);

CREATE TABLE class_challenge_submission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    challenge_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    score INT NOT NULL,
    comment VARCHAR(255),
    submit_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_class_challenge_submission_challenge (challenge_id),
    INDEX idx_class_challenge_submission_user (user_id)
);

DROP TABLE IF EXISTS sys_email_config;
CREATE TABLE sys_email_config (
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

DROP TABLE IF EXISTS document_record;
CREATE TABLE document_record (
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

INSERT INTO sys_role(code, name) VALUES ('ADMIN', '管理员'), ('USER', '普通用户'), ('TEACHER', '老师');
INSERT INTO subject(name, description, sort_order, enabled) VALUES
('高等数学', '高数学习与练习', 1, 1),
('数据结构', '数据结构学习与练习', 2, 1),
('计算机网络', '计算机网络学习与练习', 3, 1);
