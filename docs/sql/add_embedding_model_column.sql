-- 为 ai_model_config 增加 embedding_model 列，支撑 RAG 文档检索
-- 背景：RAG 需要一个独立的 embedding 模型（与聊天模型不同），复用同一供应商的 baseUrl/apiKey，
-- 仅额外记录 embedding 模型名称；该列为空表示当前启用的配置不支持文档检索。
-- 已有数据库请手动执行本文件；全新部署可直接使用 init.sql（已包含该列）。
--
-- 注意：本项目实际部署环境是 MySQL 5.7，不支持 `ADD COLUMN IF NOT EXISTS`（8.0.29+ 才有）。
-- 因此这里用普通 ALTER，只能执行一次；重复执行会报 "Duplicate column name" 错误——
-- 这是预期行为而非 bug，看到该报错说明列已经加过了，无需处理。

ALTER TABLE `ai_model_config`
    ADD COLUMN `embedding_model` VARCHAR(100) NULL DEFAULT NULL
    COMMENT 'RAG 检索用的 embedding 模型名称，为空则该配置不支持文档检索'
    AFTER `model_name`;
