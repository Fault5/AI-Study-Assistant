-- 阶段C：每日任务推送迁移（2026-08-02）
-- daily_plan / daily_plan_item：让 AI 生成的"今日任务"成为闭环的物理载体。
-- 闭环关键在 daily_plan_item.biz_id + actual_* 回写——计划里"做10道树的选择题"和用户真正
-- 去做的那份练习之间通过它建立连接，从而判定某一步是否被执行、执行效果如何。

CREATE TABLE IF NOT EXISTS daily_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    goal_id BIGINT NULL COMMENT '关联 learning_goal.id',
    plan_date DATE NOT NULL,
    planned_minutes INT NOT NULL DEFAULT 0,
    actual_minutes INT NOT NULL DEFAULT 0,
    completion_rate DECIMAL(4,3) NOT NULL DEFAULT 0 COMMENT '已完成项占比',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/IN_PROGRESS/COMPLETED/SKIPPED',
    generated_by VARCHAR(20) NOT NULL DEFAULT 'AI' COMMENT 'AI/SYSTEM/USER',
    agent_task_id BIGINT NULL COMMENT '若由 Agent 对话触发，记录 agent_task.id',
    summary TEXT NULL COMMENT 'AI 生成的当日说明与鼓励',
    adjust_reason VARCHAR(255) NULL COMMENT '本次调整原因，可解释性',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_daily_plan_user_date (user_id, plan_date),
    INDEX idx_daily_plan_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '每日学习计划';

CREATE TABLE IF NOT EXISTS daily_plan_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_id BIGINT NOT NULL COMMENT '关联 daily_plan.id',
    user_id BIGINT NOT NULL,
    item_order INT NOT NULL,
    task_type VARCHAR(20) NOT NULL COMMENT 'REVIEW复习/EXERCISE练习/NEW_LEARN新学/QA问答/DOCUMENT文档',
    subject_id BIGINT NOT NULL,
    knowledge_point_id BIGINT NULL,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    target_count INT NULL COMMENT '目标题量',
    target_minutes INT NOT NULL,
    difficulty VARCHAR(10) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/IN_PROGRESS/DONE/SKIPPED',
    biz_id BIGINT NULL COMMENT '执行回写：exercise paper_id / wrong_question_id / session_id',
    actual_count INT NULL,
    actual_correct INT NULL,
    actual_minutes INT NULL,
    mastery_delta DECIMAL(5,3) NULL COMMENT '该步实际带来的掌握度提升',
    started_at DATETIME NULL,
    finished_at DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_daily_plan_item_plan (plan_id),
    INDEX idx_daily_plan_item_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '每日计划明细项';
