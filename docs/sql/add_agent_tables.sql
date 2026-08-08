-- Agent 模块建表（agent_task / study_plan）
-- 背景：modules/agent 的 Java 代码（实体、Mapper、Service、Controller）已存在并已接入路由，
-- 但从未配套过建表 SQL，导致调用 /api/agent/chat 时报 "Table 'agent_task' doesn't exist"。
-- 本文件用于已有数据库的增量修复；全新部署可直接使用 init.sql（已包含这两张表）。

CREATE TABLE IF NOT EXISTS `agent_task` (
    `id`                    BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`               BIGINT       NOT NULL,
    `task_type`             VARCHAR(30)  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'FREE_CHAT' COMMENT 'STUDY_PLAN/SMART_REVIEW/WEAK_ANALYSIS/FREE_CHAT',
    `user_input`            TEXT         CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '本轮用户输入',
    `agent_thinking`        MEDIUMTEXT   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'Think/Act/Observe 步骤 JSON 数组',
    `agent_result`          TEXT         CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'Agent 最终回复',
    `tools_called`          TEXT         CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '本轮调用过的工具名 JSON 数组',
    `conversation_history`  MEDIUMTEXT   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '对话历史 JSON，用于多轮续聊',
    `status`                VARCHAR(20)  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/COMPLETED/FAILED',
    `create_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_user_create`(`user_id` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'Agent 对话任务';

CREATE TABLE IF NOT EXISTS `study_plan` (
    `id`                    BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`               BIGINT       NOT NULL,
    `agent_task_id`         BIGINT       NULL     COMMENT '来源的 Agent 任务ID',
    `plan_json`             TEXT         CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学习计划内容 JSON',
    `status`                VARCHAR(20)  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/COMPLETED/ARCHIVED',
    `create_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
    INDEX `idx_agent_task_id`(`agent_task_id` ASC) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 生成的学习计划';
