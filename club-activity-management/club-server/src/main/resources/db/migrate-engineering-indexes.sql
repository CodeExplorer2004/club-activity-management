-- 工程规范整改：旧库在维护窗口一次执行；新库 schema.sql 已包含这些索引。
-- 不删除数据，不由应用启动自动执行。执行前核对现有索引名称，避免重复执行。
CREATE INDEX idx_user_created ON sys_user (created_at, id);
CREATE INDEX idx_club_status_created ON club_info (status, created_at, id);
CREATE INDEX idx_club_leader_status ON club_info (leader_user_id, status, id);
CREATE INDEX idx_join_user_created ON club_join_application (user_id, created_at, id);
CREATE INDEX idx_activity_status_start ON activity_info (audit_status, start_at, id);
CREATE INDEX idx_activity_status_created ON activity_info (audit_status, created_at, id);
CREATE INDEX idx_registration_user_time ON activity_registration (user_id, registered_at, id);
