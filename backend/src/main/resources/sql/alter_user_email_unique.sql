-- 发布前清理重复邮箱并添加唯一索引
-- 1) 先检查重复邮箱（非空）
SELECT email, COUNT(*) AS cnt
FROM sys_user
WHERE email IS NOT NULL AND email <> ''
GROUP BY email
HAVING COUNT(*) > 1;

-- 2) 若存在重复，保留最小 id 的用户邮箱，其余置空
UPDATE sys_user u
JOIN (
    SELECT email, MIN(id) AS keep_id
    FROM sys_user
    WHERE email IS NOT NULL AND email <> ''
    GROUP BY email
    HAVING COUNT(*) > 1
) t ON u.email = t.email
SET u.email = NULL
WHERE u.id <> t.keep_id;

-- 3) 添加唯一索引（允许 NULL）
CREATE UNIQUE INDEX uk_sys_user_email ON sys_user(email);
