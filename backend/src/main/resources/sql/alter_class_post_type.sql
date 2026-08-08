-- 班级帖子增加类型和练习配置字段
ALTER TABLE class_post ADD COLUMN post_type VARCHAR(30) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL普通帖子, EXERCISE_ASSIGNMENT练习布置' AFTER content;
ALTER TABLE class_post ADD COLUMN exercise_config_json TEXT NULL COMMENT '练习配置JSON（学科/知识点/题型/难度/数量）' AFTER post_type;
