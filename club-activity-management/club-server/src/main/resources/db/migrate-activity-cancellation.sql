-- 已有库升级：先停止服务并备份数据库，确认两列尚不存在后仅执行一次。
-- 不删除、重置或改写现有活动和报名记录；新库使用 schema.sql 无需此脚本。
ALTER TABLE activity_info ADD COLUMN cancel_reason VARCHAR(500) NULL;
ALTER TABLE activity_info ADD COLUMN cancelled_at DATETIME NULL;
