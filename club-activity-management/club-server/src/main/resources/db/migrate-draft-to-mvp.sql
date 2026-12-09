-- 从 2026-11-10 早期草稿库升级到当前 MVP 的一次性 MySQL 8 迁移。
-- 新建数据库不需要运行；本脚本不可重复执行，执行前请备份已有数据。

-- 旧结构没有并发唯一约束。如果已经出现多条 PENDING，只保留最新一条待审，
-- 较旧记录改为 REJECTED 以保留申请历史并解除唯一约束冲突。
UPDATE club_join_application target
JOIN (
    SELECT id
    FROM (
        SELECT id,
               ROW_NUMBER() OVER (
                   PARTITION BY club_id, user_id
                   ORDER BY created_at DESC, id DESC
               ) AS row_no
        FROM club_join_application
        WHERE status = 'PENDING'
    ) ranked
    WHERE ranked.row_no > 1
) duplicate_pending ON duplicate_pending.id = target.id
SET target.status = 'REJECTED',
    target.review_reason = '系统升级：合并重复待审申请',
    target.reviewed_at = CURRENT_TIMESTAMP;

ALTER TABLE club_join_application
    ADD COLUMN pending_marker TINYINT
        GENERATED ALWAYS AS (CASE WHEN status = 'PENDING' THEN 1 ELSE NULL END) VIRTUAL,
    ADD UNIQUE INDEX uq_join_application_pending (club_id, user_id, pending_marker),
    ADD INDEX idx_join_application_club_status (club_id, status);

ALTER TABLE activity_info
    ADD INDEX idx_activity_club_status (club_id, audit_status);

ALTER TABLE activity_registration
    ADD INDEX idx_registration_activity_status (activity_id, status);

