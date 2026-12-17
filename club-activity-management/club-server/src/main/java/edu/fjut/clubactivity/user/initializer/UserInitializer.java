package edu.fjut.clubactivity.user.initializer;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.user.entity.Role;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.entity.UserRole;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.RoleMapper;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 初始化固定角色和本地演示管理员。
 *
 * <p>初始化器具备幂等性，多次启动不会重复插入。正式部署时应通过环境配置更换
 * 默认管理员密码，MVP 先保留一个可复现的本地演示入口。</p>
 */
@Component
public class UserInitializer implements ApplicationRunner {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final String demoAdminPassword;

    public UserInitializer(UserMapper userMapper,
                           RoleMapper roleMapper,
                           UserRoleMapper userRoleMapper,
                           PasswordEncoder passwordEncoder,
                           @Value("${club.demo-admin.password:}") String demoAdminPassword) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.demoAdminPassword = demoAdminPassword;
    }

    /** 应用启动时幂等补齐角色；仅显式配置演示密码时才创建默认管理员。 */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureRole(RoleCode.STUDENT.code(), "普通学生");
        ensureRole(RoleCode.LEADER.code(), "社团负责人");
        Role adminRole = ensureRole(RoleCode.ADMIN.code(), "系统管理员");

        // 未显式配置演示密码的环境只初始化角色，不创建公开已知密码的管理员。
        if (demoAdminPassword.isBlank()) {
            return;
        }

        User admin = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin"));
        if (admin == null) {
            admin = new User();
            admin.setStudentNo("admin");
            admin.setRealName("系统管理员");
            admin.setPasswordHash(passwordEncoder.encode(demoAdminPassword));
            admin.setEnabled(true);
            userMapper.insert(admin);

            UserRole relation = new UserRole();
            relation.setUserId(admin.getId());
            relation.setRoleId(adminRole.getId());
            userRoleMapper.insert(relation);
        }
    }

    private Role ensureRole(String code, String name) {
        Role existing = roleMapper.selectOne(Wrappers.<Role>lambdaQuery()
                .eq(Role::getRoleCode, code));
        if (existing != null) {
            return existing;
        }
        Role role = new Role();
        role.setRoleCode(code);
        role.setRoleName(name);
        roleMapper.insert(role);
        return role;
    }
}
