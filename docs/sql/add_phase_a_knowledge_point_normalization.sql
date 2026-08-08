-- 阶段A：知识点规范化（knowledge_point_id 外键化）迁移（2026-07-30，修订版）
-- 目标：把 exercise_record / wrong_question 里 AI 自由文本 topic 收敛到 knowledge_point 的规范化外键，
--       解决"同一考点不同表述被算成多个知识点"导致画像碎片化的问题。
-- 修订：修正清理时机——先批量创建缺失 KP 并回填 kp_id，再清理未被引用的污染数据，
--       避免把"描述是 AI问答自动补充 但确实被练习过"的真实考点误删。
-- MySQL 5.7 不支持 ADD COLUMN IF NOT EXISTS，用存储过程做幂等。

DELIMITER $$

DROP PROCEDURE IF EXISTS phase_a_add_columns$$
CREATE PROCEDURE phase_a_add_columns()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'exercise_record'
                     AND column_name = 'knowledge_point_id') THEN
        ALTER TABLE exercise_record
            ADD COLUMN knowledge_point_id BIGINT NULL
            COMMENT '对应 knowledge_point.id，知识点规范化后非空'
            AFTER topic;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'wrong_question'
                     AND column_name = 'knowledge_point_id') THEN
        ALTER TABLE wrong_question
            ADD COLUMN knowledge_point_id BIGINT NULL
            COMMENT '对应 knowledge_point.id，知识点规范化后非空'
            AFTER difficulty;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'knowledge_point'
                     AND column_name = 'alias_json') THEN
        ALTER TABLE knowledge_point
            ADD COLUMN alias_json JSON NULL
            COMMENT '别名数组，用于 resolveByText 将 AI 表述漂移收敛到同一知识点'
            AFTER description;
    END IF;
END$$

DELIMITER ;

CALL phase_a_add_columns();
DROP PROCEDURE IF EXISTS phase_a_add_columns;

-- 1. 批量创建缺失的 KP：凡是在 exercise_record 被练习过、但 knowledge_point 表中不存在同名记录的
--    topic 文本，都创建为新的 KP（description 不写"AI问答自动补充"，避免污染标记）。
--    用 INSERT ... SELECT 从 exercise_record 去重后插入，幂等（依赖 uk_subject_name 唯一键 + 不存在检查）。
INSERT INTO knowledge_point (subject_id, name, description, sort_order, enabled)
SELECT DISTINCT er.subject_id, er.topic, '由历史练习记录自动创建', 0, 1
FROM exercise_record er
WHERE er.topic IS NOT NULL
  AND er.topic <> '错题重做'
  AND NOT EXISTS (
      SELECT 1 FROM knowledge_point kp
      WHERE kp.subject_id = er.subject_id AND kp.name = er.topic
  );

-- 2. 回填历史 exercise_record 的 knowledge_point_id：
--    通过 (subject_id, topic) 精确匹配 knowledge_point.name（含刚才批量创建的）
UPDATE exercise_record er
JOIN knowledge_point kp ON kp.subject_id = er.subject_id
                       AND kp.name = er.topic
SET er.knowledge_point_id = kp.id
WHERE er.knowledge_point_id IS NULL
  AND er.topic IS NOT NULL
  AND er.topic <> '错题重做';

-- 3. 回填历史 wrong_question 的 knowledge_point_id：继承其源 exercise_record 的 kp_id
UPDATE wrong_question wq
JOIN exercise_record er ON er.id = wq.source_exercise_id
SET wq.knowledge_point_id = er.knowledge_point_id
WHERE wq.knowledge_point_id IS NULL
  AND er.knowledge_point_id IS NOT NULL;

-- 4. 清理知识污染数据：删除"AI问答自动补充"描述、且从未被练习/错题引用过的记录。
--    这些是聊天话题（"Python学习路径""开发文档"等），不是真正的考点。
DELETE kp FROM knowledge_point kp
WHERE kp.description = 'AI问答自动补充'
  AND NOT EXISTS (SELECT 1 FROM exercise_record er WHERE er.knowledge_point_id = kp.id)
  AND NOT EXISTS (SELECT 1 FROM wrong_question wq WHERE wq.knowledge_point_id = kp.id);

-- 5. 为已知考点写示例别名（可选，按实际需要扩展，供 resolveByText 二级匹配）
-- UPDATE knowledge_point SET alias_json = JSON_ARRAY('HTTP', 'http') WHERE name = 'http协议';
