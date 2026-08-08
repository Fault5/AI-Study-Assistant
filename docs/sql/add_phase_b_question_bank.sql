-- 阶段B：题库沉淀 + 单题用时采集迁移（2026-08-02）
-- 1. 新建 question_bank 表：AI 生成的题目沉淀复用，全站正确率用于校准真实难度
-- 2. exercise_record 新增 question_id（题库外键）、elapsed_seconds（单题耗时）
-- MySQL 5.7 不支持 ADD COLUMN IF NOT EXISTS，用存储过程做幂等。

CREATE TABLE IF NOT EXISTS question_bank (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    subject_id BIGINT NOT NULL,
    knowledge_point_id BIGINT NULL COMMENT '对应 knowledge_point.id',
    question_type VARCHAR(20) NOT NULL,
    difficulty VARCHAR(10) NOT NULL COMMENT 'AI 自标难度（预设），真实难度以 correct_rate 为准',
    stem TEXT NOT NULL,
    options_json JSON NULL,
    correct_answer TEXT NULL,
    analysis TEXT NULL,
    stem_md5 VARCHAR(32) NOT NULL COMMENT '题干去重键：MD5(stem)',
    source VARCHAR(20) NOT NULL DEFAULT 'AI_GENERATED',
    use_count INT NOT NULL DEFAULT 0 COMMENT '被采用次数',
    correct_rate DECIMAL(4,3) NULL COMMENT '全站作答正确率，指数滑动平均',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_question_bank_stem (stem_md5),
    INDEX idx_question_bank_kp (knowledge_point_id),
    INDEX idx_question_bank_subject (subject_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 题目题库';

DELIMITER $$

DROP PROCEDURE IF EXISTS phase_b_add_exercise_record_columns$$
CREATE PROCEDURE phase_b_add_exercise_record_columns()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'exercise_record'
                     AND column_name = 'question_id') THEN
        ALTER TABLE exercise_record
            ADD COLUMN question_id BIGINT NULL
            COMMENT '对应 question_bank.id，自由练习/错题重做路径可能为空'
            AFTER knowledge_point_id;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'exercise_record'
                     AND column_name = 'elapsed_seconds') THEN
        ALTER TABLE exercise_record
            ADD COLUMN elapsed_seconds INT NULL
            COMMENT '该题作答耗时（秒），供难度校准与复习质量评分'
            AFTER is_correct;
    END IF;
END$$

DELIMITER ;

CALL phase_b_add_exercise_record_columns();
DROP PROCEDURE IF EXISTS phase_b_add_exercise_record_columns;
