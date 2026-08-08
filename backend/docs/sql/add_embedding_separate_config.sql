-- 为 ai_model_config 表添加独立的 embedding 配置字段
-- 支持聊天模型和 embedding 模型使用不同的供应商

ALTER TABLE `ai_model_config`
    ADD COLUMN `embedding_base_url` VARCHAR(255) NULL DEFAULT NULL
    COMMENT 'embedding 模型的 base URL，为空则复用 base_url'
    AFTER `embedding_model`,
    ADD COLUMN `embedding_api_key` VARCHAR(255) NULL DEFAULT NULL
    COMMENT 'embedding 模型的 API Key，为空则复用 api_key'
    AFTER `embedding_base_url`;
