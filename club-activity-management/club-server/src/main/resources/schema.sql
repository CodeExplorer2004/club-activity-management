CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    student_no VARCHAR(32) NOT NULL UNIQUE,
    real_name VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(255),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_created (created_at, id)
);

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(32) NOT NULL UNIQUE,
    role_name VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    UNIQUE (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id)
);

CREATE TABLE IF NOT EXISTS club_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    club_name VARCHAR(100) NOT NULL UNIQUE,
    logo_url VARCHAR(255),
    description VARCHAR(1000) NOT NULL,
    leader_user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_club_status_created (status, created_at, id),
    INDEX idx_club_leader_status (leader_user_id, status, id),
    FOREIGN KEY (leader_user_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS club_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    club_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    member_role VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (club_id, user_id),
    FOREIGN KEY (club_id) REFERENCES club_info(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS club_join_application (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    club_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    apply_reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    review_reason VARCHAR(500),
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- 仅待审记录生成 1，已处理记录生成 NULL；唯一约束允许保留多轮历史，但禁止两个待审记录。
    pending_marker TINYINT GENERATED ALWAYS AS (
        CASE WHEN status = 'PENDING' THEN 1 ELSE NULL END
    ),
    UNIQUE (club_id, user_id, pending_marker),
    INDEX idx_join_application_club_status (club_id, status),
    INDEX idx_join_user_created (user_id, created_at, id),
    FOREIGN KEY (club_id) REFERENCES club_info(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS activity_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    club_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    location VARCHAR(200) NOT NULL,
    capacity INT NOT NULL,
    signup_start_at DATETIME NOT NULL,
    signup_end_at DATETIME NOT NULL,
    start_at DATETIME NOT NULL,
    end_at DATETIME NOT NULL,
    audit_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    reject_reason VARCHAR(500),
    cancel_reason VARCHAR(500),
    cancelled_at DATETIME,
    created_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_activity_club_status (club_id, audit_status),
    INDEX idx_activity_status_start (audit_status, start_at, id),
    INDEX idx_activity_status_created (audit_status, created_at, id),
    FOREIGN KEY (club_id) REFERENCES club_info(id),
    FOREIGN KEY (created_by) REFERENCES sys_user(id)
);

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

CREATE TABLE IF NOT EXISTS activity_audit (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    auditor_id BIGINT NOT NULL,
    decision VARCHAR(20) NOT NULL,
    reason VARCHAR(500),
    audited_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (activity_id) REFERENCES activity_info(id),
    FOREIGN KEY (auditor_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS activity_registration (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED',
    registered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at DATETIME,
    UNIQUE (activity_id, user_id),
    INDEX idx_registration_activity_status (activity_id, status),
    INDEX idx_registration_user_time (user_id, registered_at, id),
    FOREIGN KEY (activity_id) REFERENCES activity_info(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS activity_attendance (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    registration_id BIGINT NOT NULL UNIQUE,
    checked_in_by BIGINT NOT NULL,
    checked_in_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (registration_id) REFERENCES activity_registration(id),
    FOREIGN KEY (checked_in_by) REFERENCES sys_user(id)
);

CREATE TABLE IF NOT EXISTS activity_review (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    score INT NOT NULL,
    review_content VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (activity_id, user_id),
    FOREIGN KEY (activity_id) REFERENCES activity_info(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
);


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
