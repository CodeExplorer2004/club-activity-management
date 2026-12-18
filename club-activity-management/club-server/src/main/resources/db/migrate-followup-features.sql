-- 后续功能统一升级：社团Logo、用户头像、站内消息（MySQL 8）。
-- 适用：尚未执行本次图片与消息结构升级的已有项目库。
-- 执行前停止后端、备份并选中目标数据库（开发默认 club_activity）。
-- 本文件不指定USE，所有语句作用于当前选中的数据库。
-- 新库使用schema.sql即可，无需执行本文件。
-- 如果已经执行过原三个分项脚本，不要重复执行本文件。
-- 只新增两个可空字段和一张表，不删除或改写已有业务记录。

-- 1. 社团Logo地址
ALTER TABLE club_info ADD COLUMN logo_url VARCHAR(255) NULL;

-- 2. 用户头像地址
ALTER TABLE sys_user ADD COLUMN avatar_url VARCHAR(255) NULL;

-- 3. 站内消息表
CREATE TABLE IF NOT EXISTS notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(120) NOT NULL,
    content VARCHAR(1000) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notification_user_read_created (user_id, is_read, created_at, id),
    INDEX idx_notification_user_created (user_id, created_at, id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);
