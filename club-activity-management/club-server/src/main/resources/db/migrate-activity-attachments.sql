-- 活动资料归档（MySQL 8）。旧库先停止后端、备份并选中目标库后执行。新库使用 schema.sql。
CREATE TABLE IF NOT EXISTS activity_attachment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    category VARCHAR(20) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(36) NOT NULL UNIQUE,
    size_bytes BIGINT NOT NULL,
    uploader_id BIGINT NOT NULL,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_attachment_activity_time (activity_id, uploaded_at, id),
    FOREIGN KEY (activity_id) REFERENCES activity_info(id),
    FOREIGN KEY (uploader_id) REFERENCES sys_user(id)
);
