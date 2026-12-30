-- ============================================================
-- 社团活动管理系统：本地演示数据完整重置脚本（MySQL 8）
-- 警告：本脚本会删除 club_activity 中现有业务数据，不可恢复。
-- 执行前必须停止后端，避免旧登录会话或并发写入影响重置结果。
-- ============================================================

USE club_activity;
SET NAMES utf8mb4;
-- 后端业务时区固定为 Asia/Shanghai，演示时间也统一按东八区生成。
SET SESSION time_zone = '+08:00';

-- 固定使用本地演示密码 admin123 的 BCrypt 哈希。
-- 这样脚本不依赖旧 admin 账号，已导入表结构后即可完整执行。
SET @demo_password_hash = '$2a$10$bgmc0ynCocWKpsq5BTkEHum8odot7QoxCjF1qZnzJShhXTkzjul6a';

-- 按外键依赖从子表到父表清理；TRUNCATE 同时重置自增主键，
-- 使后续固定演示数据在每次执行后都得到相同 ID。
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE announcement;
TRUNCATE TABLE notification;
TRUNCATE TABLE activity_review;
TRUNCATE TABLE activity_attendance;
TRUNCATE TABLE activity_registration;
TRUNCATE TABLE activity_attachment;
TRUNCATE TABLE activity_audit;
TRUNCATE TABLE activity_info;
TRUNCATE TABLE club_join_application;
TRUNCATE TABLE club_member;
TRUNCATE TABLE club_info;
TRUNCATE TABLE sys_user_role;
TRUNCATE TABLE sys_user;
SET FOREIGN_KEY_CHECKS = 1;

-- sys_role 是基础字典，不清空；若只导入过表结构，则在此补齐必需角色。
INSERT INTO sys_role (role_code, role_name) VALUES
('ADMIN', '系统管理员'),
('LEADER', '社团负责人'),
('STUDENT', '学生')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- 账号：admin + 8 名十位数字学号学生。所有账号仅用于本地演示，
-- 密码统一与开发管理员一致：admin123。
INSERT INTO sys_user (student_no, real_name, password_hash, enabled) VALUES
('admin',      '系统管理员', @demo_password_hash, TRUE),
('2026000001', '林晨',       @demo_password_hash, TRUE),
('2026000002', '周扬',       @demo_password_hash, TRUE),
('2026000003', '陈曦',       @demo_password_hash, TRUE),
('2026000004', '王雨',       @demo_password_hash, TRUE),
('2026000005', '李明',       @demo_password_hash, TRUE),
('2026000006', '赵悦',       @demo_password_hash, TRUE),
('2026000007', '孙浩',       @demo_password_hash, TRUE),
('2026000008', '刘佳',       @demo_password_hash, TRUE);

-- 每名学生都有 STUDENT 角色；前三名学生同时担任社团负责人。
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON r.role_code = 'ADMIN'
WHERE u.student_no = 'admin';

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON r.role_code = 'STUDENT'
WHERE u.student_no <> 'admin';

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON r.role_code = 'LEADER'
WHERE u.student_no IN ('2026000001', '2026000002', '2026000003');

-- 林晨同时负责人工智能协会和摄影协会，展示“一人负责多个社团”。
INSERT INTO club_info (club_name, description, leader_user_id, status) VALUES
('人工智能协会', '面向人工智能、机器学习与应用开发的技术交流社团。', 2, 'ACTIVE'),
('羽毛球协会',   '组织日常训练、趣味比赛与校际体育交流活动。',       3, 'ACTIVE'),
('青年志愿者协会', '开展校园服务、社区志愿与公益宣传活动。',         4, 'ACTIVE'),
('摄影协会',     '分享摄影技巧，组织采风、作品交流与主题展览。',     2, 'ACTIVE');

INSERT INTO club_member (club_id, user_id, member_role, status) VALUES
(1, 2, 'LEADER', 'ACTIVE'),
(2, 3, 'LEADER', 'ACTIVE'),
(3, 4, 'LEADER', 'ACTIVE'),
(4, 2, 'LEADER', 'ACTIVE'),
(1, 5, 'MEMBER', 'ACTIVE'),
(2, 6, 'MEMBER', 'ACTIVE');

-- 同时包含已通过、待审核和已驳回申请，负责人页面打开即有内容。
INSERT INTO club_join_application
    (club_id, user_id, apply_reason, status, review_reason, reviewed_by, reviewed_at, created_at)
VALUES
(1, 5, '希望参与人工智能项目实践和技术分享。', 'APPROVED', '欢迎加入协会。', 2,
 DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 13 DAY)),
(2, 6, '喜欢羽毛球，希望参加日常训练。', 'APPROVED', '申请信息完整。', 3,
 DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY)),
(1, 8, '正在学习 Python，希望认识更多同学。', 'PENDING', NULL, NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 9, '希望参与志愿服务。', 'REJECTED', '请补充可参与的时间段。', 4,
 DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(4, 7, '喜欢校园摄影，希望学习后期处理。', 'PENDING', NULL, NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- 8 个活动覆盖：报名中、待开始、进行中、已结束、待审核、已驳回和草稿。
INSERT INTO activity_info
    (club_id, title, description, location, capacity,
     signup_start_at, signup_end_at, start_at, end_at,
     audit_status, reject_reason, created_by, created_at, updated_at)
VALUES
(1, '人工智能应用分享会', '分享大模型、计算机视觉和课程项目实践经验。', '学术报告厅A', 80,
 DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY),
 DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 5 DAY), INTERVAL 3 HOUR),
 'APPROVED', NULL, 2, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1, 'Python数据分析工作坊', '使用真实数据完成清洗、分析和可视化。', '实验楼302', 40,
 DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY),
 DATE_ADD(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 7 DAY), INTERVAL 3 HOUR),
 'PENDING', NULL, 2, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW()),
(2, '羽毛球新生交流赛', '以球会友的双打交流活动，现场随机组队。', '体育馆2号场', 32,
 DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY),
 DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR),
 'APPROVED', NULL, 3, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 11 DAY)),
(3, '社区敬老志愿服务', '协助社区开展数字设备使用指导和环境整理。', '阳光社区服务中心', 30,
 DATE_SUB(NOW(), INTERVAL 15 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY),
 DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 7 DAY), INTERVAL 4 HOUR),
 'APPROVED', NULL, 4, DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 17 DAY)),
(4, '校园秋景摄影采风', '分组拍摄校园秋景并在活动后开展作品点评。', '图书馆南门', 25,
 DATE_SUB(NOW(), INTERVAL 7 DAY), DATE_SUB(NOW(), INTERVAL 1 HOUR),
 DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 1 DAY), INTERVAL 3 HOUR),
 'APPROVED', NULL, 2, DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY)),
(4, '无人机航拍体验', '讲解基础飞行规范并体验校园航拍。', '田径场', 20,
 DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY),
 DATE_ADD(NOW(), INTERVAL 8 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 8 DAY), INTERVAL 2 HOUR),
 'REJECTED', '活动方案缺少安全保障和设备管理说明。', 2,
 DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, '周末基础训练营', '面向零基础同学的握拍、步法和发球训练。', '体育馆1号场', 24,
 DATE_ADD(NOW(), INTERVAL 4 DAY), DATE_ADD(NOW(), INTERVAL 8 DAY),
 DATE_ADD(NOW(), INTERVAL 9 DAY), DATE_ADD(DATE_ADD(NOW(), INTERVAL 9 DAY), INTERVAL 2 HOUR),
 'DRAFT', NULL, 3, NOW(), NOW()),
(1, '算法入门公开课', '通过排序与搜索案例理解基础算法思想。', '教学楼B201', 60,
 DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY),
 DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 3 DAY), INTERVAL 2 HOUR),
 'APPROVED', NULL, 2, DATE_SUB(NOW(), INTERVAL 15 DAY), DATE_SUB(NOW(), INTERVAL 14 DAY));

INSERT INTO activity_audit (activity_id, auditor_id, decision, reason, audited_at) VALUES
(1, 1, 'APPROVE', '活动主题明确，方案完整。', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 1, 'APPROVE', '场地和安全方案符合要求。', DATE_SUB(NOW(), INTERVAL 11 DAY)),
(4, 1, 'APPROVE', '志愿服务内容安排合理。', DATE_SUB(NOW(), INTERVAL 17 DAY)),
(5, 1, 'APPROVE', '采风路线和人员安排清晰。', DATE_SUB(NOW(), INTERVAL 8 DAY)),
(6, 1, 'REJECT', '活动方案缺少安全保障和设备管理说明。', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(8, 1, 'APPROVE', '课程内容适合初学者。', DATE_SUB(NOW(), INTERVAL 14 DAY));

INSERT INTO activity_registration
    (activity_id, user_id, status, registered_at, cancelled_at)
VALUES
(1, 5, 'REGISTERED', DATE_SUB(NOW(), INTERVAL 1 DAY), NULL),
(1, 6, 'REGISTERED', DATE_SUB(NOW(), INTERVAL 12 HOUR), NULL),
(3, 5, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 5 DAY), NULL),
(3, 7, 'REGISTERED', DATE_SUB(NOW(), INTERVAL 4 DAY), NULL),
(4, 6, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 12 DAY), NULL),
(4, 7, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 11 DAY), NULL),
(4, 8, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 11 DAY), NULL),
(5, 5, 'REGISTERED', DATE_SUB(NOW(), INTERVAL 4 DAY), NULL),
(5, 6, 'REGISTERED', DATE_SUB(NOW(), INTERVAL 3 DAY), NULL),
(8, 5, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 10 DAY), NULL),
(8, 6, 'CHECKED_IN', DATE_SUB(NOW(), INTERVAL 9 DAY), NULL),
(8, 7, 'CANCELLED', DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 9 DAY));

INSERT INTO activity_attendance (registration_id, checked_in_by, checked_in_at) VALUES
((SELECT id FROM activity_registration WHERE activity_id = 3 AND user_id = 5), 3, DATE_SUB(NOW(), INTERVAL 45 MINUTE)),
((SELECT id FROM activity_registration WHERE activity_id = 4 AND user_id = 8), 4, DATE_SUB(NOW(), INTERVAL 7 DAY)),
((SELECT id FROM activity_registration WHERE activity_id = 4 AND user_id = 6), 4, DATE_SUB(NOW(), INTERVAL 7 DAY)),
((SELECT id FROM activity_registration WHERE activity_id = 4 AND user_id = 7), 4, DATE_SUB(NOW(), INTERVAL 7 DAY)),
((SELECT id FROM activity_registration WHERE activity_id = 8 AND user_id = 5), 2, DATE_SUB(NOW(), INTERVAL 3 DAY)),
((SELECT id FROM activity_registration WHERE activity_id = 8 AND user_id = 6), 2, DATE_SUB(NOW(), INTERVAL 3 DAY));

INSERT INTO activity_review (activity_id, user_id, score, review_content, created_at) VALUES
(4, 6, 5, '活动组织有序，帮助社区居民解决了实际问题。', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(4, 7, 4, '志愿服务很有意义，希望下次增加更多互动环节。', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(8, 5, 5, '案例讲解清楚，适合刚开始学习算法的同学。', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(8, 6, 4, '内容很实用，练习题如果再多一些会更好。', DATE_SUB(NOW(), INTERVAL 2 DAY));

