-- Agent 模块数据库迁移
-- 智能学习助手 Agent 改造

-- Agent 任务记录表
CREATE TABLE IF NOT EXISTS agent_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    task_type VARCHAR(50) NOT NULL DEFAULT 'FREE_CHAT',
    user_input TEXT,
    agent_thinking TEXT COMMENT 'Agent 思考过程 JSON',
    agent_result TEXT COMMENT 'Agent 最终输出',
    tools_called TEXT COMMENT '调用的工具列表 JSON',
    conversation_history MEDIUMTEXT COMMENT '对话历史 JSON（支持多轮对话）',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 任务记录';

-- 学习计划表（Agent 生成的动态计划）
CREATE TABLE IF NOT EXISTS study_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    agent_task_id BIGINT,
    plan_json TEXT COMMENT '计划内容 JSON',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / COMPLETED / ARCHIVED',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_agent_task_id (agent_task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 生成的学习计划';
