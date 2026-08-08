-- 阶段D：分数目标 + 掌握度分值权重迁移（2026-08-02）
-- 1. knowledge_point 新增 exam_weight：考试分值权重，用于目标分数预估
-- 2. learning_goal 重构：新增 subject_id / title / target_score / daily_minutes /
--    start_date / target_date / estimated_score / status，并去掉 user_id 唯一约束（多目标）
-- MySQL 5.7 不支持 ADD COLUMN IF NOT EXISTS / DROP INDEX IF EXISTS，用存储过程幂等。

DELIMITER $$

DROP PROCEDURE IF EXISTS phase_d_add_kp_exam_weight$$
CREATE PROCEDURE phase_d_add_kp_exam_weight()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'knowledge_point'
                     AND column_name = 'exam_weight') THEN
        ALTER TABLE knowledge_point
            ADD COLUMN exam_weight DECIMAL(5,2) NOT NULL DEFAULT 1.00
            COMMENT '考试分值权重，用于目标分数预估' AFTER alias_json;
    END IF;
END$$

DROP PROCEDURE IF EXISTS phase_d_add_goal_columns$$
CREATE PROCEDURE phase_d_add_goal_columns()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'subject_id') THEN
        ALTER TABLE learning_goal ADD COLUMN subject_id BIGINT NULL COMMENT '目标科目' AFTER user_id;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'title') THEN
        ALTER TABLE learning_goal ADD COLUMN title VARCHAR(100) NULL COMMENT '目标名称' AFTER subject_id;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'target_score') THEN
        ALTER TABLE learning_goal ADD COLUMN target_score INT NULL COMMENT '目标分数' AFTER title;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'daily_minutes') THEN
        ALTER TABLE learning_goal ADD COLUMN daily_minutes INT NULL COMMENT '每日学习时长（分钟）' AFTER target_score;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'start_date') THEN
        ALTER TABLE learning_goal ADD COLUMN start_date DATE NULL COMMENT '开始日期' AFTER daily_minutes;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'target_date') THEN
        ALTER TABLE learning_goal ADD COLUMN target_date DATE NULL COMMENT '目标达成日/考试日' AFTER start_date;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'estimated_score') THEN
        ALTER TABLE learning_goal ADD COLUMN estimated_score DECIMAL(5,2) NULL COMMENT '当前预估分' AFTER target_date;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'learning_goal'
                     AND column_name = 'status') THEN
        ALTER TABLE learning_goal ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
            COMMENT 'ACTIVE/ACHIEVED/EXPIRED/ABANDONED' AFTER estimated_score;
    END IF;
END$$

DROP PROCEDURE IF EXISTS phase_d_drop_goal_user_unique$$
CREATE PROCEDURE phase_d_drop_goal_user_unique()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.statistics
               WHERE table_schema = DATABASE()
                 AND table_name = 'learning_goal'
                 AND index_name = 'idx_learning_goal_user'
                 AND non_unique = 0) THEN
        ALTER TABLE learning_goal DROP INDEX idx_learning_goal_user;
    END IF;
    -- 兼容旧版建表可能用了 PRIMARY/UNIQUE 命名
    IF EXISTS (SELECT 1 FROM information_schema.statistics
               WHERE table_schema = DATABASE()
                 AND table_name = 'learning_goal'
                 AND index_name = 'uk_learning_goal_user'
                 AND non_unique = 0) THEN
        ALTER TABLE learning_goal DROP INDEX uk_learning_goal_user;
    END IF;
END$$

DELIMITER ;

CALL phase_d_add_kp_exam_weight();
DROP PROCEDURE IF EXISTS phase_d_add_kp_exam_weight;

CALL phase_d_add_goal_columns();
DROP PROCEDURE IF EXISTS phase_d_add_goal_columns;

CALL phase_d_drop_goal_user_unique();
DROP PROCEDURE IF EXISTS phase_d_drop_goal_user_unique;

-- 若要去掉 user_id 上的 UNIQUE（部分旧版建表直接给 user_id 加 UNIQUE 约束，无命名索引），
-- 上面存储过程只处理了命名索引；MySQL 无法直接 DROP 匿名唯一约束，需重建表。
-- 本迁移假定生产库的约束是命名索引（idx_learning_goal_user / uk_learning_goal_user），已覆盖。
-- 若执行后仍提示唯一冲突，需手动 DROP INDEX（查看 SHOW INDEX FROM learning_goal 确认索引名）。
