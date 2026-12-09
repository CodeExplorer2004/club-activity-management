-- 可选演示数据脚本（不会由 Spring Boot 自动执行）。
--
-- 使用步骤：
-- 1. 先在注册页面创建学号为 2026000001 的账号；
-- 2. 启动后端，让 UserInitializer 建好三个角色；
-- 3. 再手动执行本文件。
--
-- 脚本只创建“人工智能协会”以及负责人关系，不保存任何明文密码。

INSERT INTO club_info (club_name, description, leader_user_id, status)
SELECT '人工智能协会', '面向人工智能学习、技术交流和项目实践的学生社团。', u.id, 'ACTIVE'
FROM sys_user u
WHERE u.student_no = '2026000001'
  AND NOT EXISTS (
      SELECT 1 FROM club_info c WHERE c.club_name = '人工智能协会'
  );

INSERT INTO club_member (club_id, user_id, member_role, status)
SELECT c.id, u.id, 'LEADER', 'ACTIVE'
FROM club_info c
JOIN sys_user u ON u.student_no = '2026000001'
WHERE c.club_name = '人工智能协会'
  AND c.leader_user_id = u.id
  AND NOT EXISTS (
      SELECT 1
      FROM club_member m
      WHERE m.club_id = c.id AND m.user_id = u.id
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u
JOIN sys_role r ON r.role_code = 'LEADER'
JOIN club_info c ON c.club_name = '人工智能协会' AND c.leader_user_id = u.id
WHERE u.student_no = '2026000001'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_user_role ur
      WHERE ur.user_id = u.id AND ur.role_id = r.id
  );

