-- 全校与社团公告（MySQL 8）。旧库先停止后端、备份并选中目标库后执行。新库使用 schema.sql。
CREATE TABLE IF NOT EXISTS announcement (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    club_id BIGINT NULL,
    title VARCHAR(120) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    publisher_id BIGINT NOT NULL,
    publisher_role VARCHAR(20) NOT NULL,
    published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    withdrawn_by BIGINT NULL,
    withdrawn_at DATETIME NULL,
    INDEX idx_announcement_visible (withdrawn_at, published_at, id),
    INDEX idx_announcement_club (club_id, published_at, id),
    FOREIGN KEY (club_id) REFERENCES club_info(id),
    FOREIGN KEY (publisher_id) REFERENCES sys_user(id),
    FOREIGN KEY (withdrawn_by) REFERENCES sys_user(id)
);
