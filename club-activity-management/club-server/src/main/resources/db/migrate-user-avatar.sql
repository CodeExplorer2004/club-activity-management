-- 已有数据库执行一次；新库已由schema.sql提供。
ALTER TABLE sys_user ADD COLUMN avatar_url VARCHAR(255) NULL;
