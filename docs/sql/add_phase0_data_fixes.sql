-- 阶段0 数据修复迁移（2026-07-28）
-- 1. wrong_question 新增 topic / difficulty 列，并从 exercise_record 回填历史数据
--    修复：错题重做时 topic 被硬编码为"错题重做"，导致重做成绩不回流到真实知识点掌握度
-- 2. review_task 清理重复数据 + 加唯一索引
--    修复：定时任务每天为同一道错题重复生成提醒任务（实测单题堆积 102 条）
-- MySQL 5.7 不支持 ADD COLUMN IF NOT EXISTS，故用存储过程做幂等

DELIMITER $$

DROP PROCEDURE IF EXISTS phase0_add_wrong_question_columns$$
CREATE PROCEDURE phase0_add_wrong_question_columns()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'wrong_question'
                     AND column_name = 'topic') THEN
        ALTER TABLE wrong_question
            ADD COLUMN topic VARCHAR(255) NULL
            COMMENT '原题所属知识点文本，用于错题重做时回填' AFTER question_type;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'wrong_question'
                     AND column_name = 'difficulty') THEN
        ALTER TABLE wrong_question
            ADD COLUMN difficulty VARCHAR(20) NULL
            COMMENT '原题难度文本，用于错题重做时回填' AFTER topic;
    END IF;
END$$

DROP PROCEDURE IF EXISTS phase0_add_review_task_unique_index$$
CREATE PROCEDURE phase0_add_review_task_unique_index()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE()
                     AND table_name = 'review_task'
                     AND index_name = 'uk_review_task_dedup') THEN
        ALTER TABLE review_task
            ADD UNIQUE INDEX uk_review_task_dedup (user_id, wrong_question_id, scheduled_at);
    END IF;
END$$

DELIMITER ;

CALL phase0_add_wrong_question_columns();
DROP PROCEDURE IF EXISTS phase0_add_wrong_question_columns;

-- 回填历史错题的 topic / difficulty（排除已被污染成"错题重做"的记录）
UPDATE wrong_question wq
JOIN exercise_record er ON wq.source_exercise_id = er.id
SET wq.topic = er.topic, wq.difficulty = er.difficulty
WHERE wq.topic IS NULL
  AND er.topic IS NOT NULL
  AND er.topic <> '错题重做';

-- 清理 review_task 重复行：同一 (user_id, wrong_question_id, scheduled_at) 只保留 id 最小的
DELETE rt FROM review_task rt
JOIN (
    SELECT user_id, wrong_question_id, scheduled_at, MIN(id) AS keep_id
    FROM review_task
    GROUP BY user_id, wrong_question_id, scheduled_at
) k ON rt.user_id = k.user_id
   AND rt.wrong_question_id = k.wrong_question_id
   AND rt.scheduled_at = k.scheduled_at
   AND rt.id <> k.keep_id;

CALL phase0_add_review_task_unique_index();
DROP PROCEDURE IF EXISTS phase0_add_review_task_unique_index;
