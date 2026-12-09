package edu.fjut.clubactivity.auth.service;

import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserMapper userMapper;

    @Test
    void registerHashesPasswordAndAssignsStudentRole() {
        long userId = authService.register(new UserRegisterDTO("20260001", "测试学生", "Password123"));

        String hash = jdbcTemplate.queryForObject(
                "select password_hash from sys_user where id = ?", String.class, userId);
        Integer studentRoleCount = jdbcTemplate.queryForObject("""
                select count(*) from sys_user_role ur
                join sys_role r on r.id = ur.role_id
                where ur.user_id = ? and r.role_code = 'STUDENT'
                """, Integer.class, userId);

        assertThat(hash).isNotEqualTo("Password123");
        assertThat(new BCryptPasswordEncoder().matches("Password123", hash)).isTrue();
        assertThat(studentRoleCount).isEqualTo(1);
    }

    @Test
    void registerRejectsDuplicateStudentNumber() {
        UserRegisterDTO request = new UserRegisterDTO("20260002", "第一位学生", "Password123");
        authService.register(request);

        assertThatThrownBy(() -> authService.register(
                new UserRegisterDTO("20260002", "第二位学生", "Password456")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该学号已经注册");
    }

    @Test
    void registerRejectsPasswordLongerThanBcryptUtf8Limit() {
        // 26 个字符没有超过 DTO 的字符数上限，但中文按 UTF-8 编码后会超过 BCrypt 的 72 字节限制。
        String tooLong = "A1" + "中".repeat(24);

        assertThatThrownBy(() -> authService.register(
                new UserRegisterDTO("20260003", "长密码学生", tooLong)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("密码的 UTF-8 编码不能超过72字节");
    }

    @Test
    void loginRejectsWrongPasswordAndDisabledAccount() {
        long userId = authService.register(new UserRegisterDTO("20260004", "受限学生", "Password123"));

        assertThatThrownBy(() -> authService.login(new UserLoginDTO("20260004", "wrong-password")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("学号或密码错误");

        User disabledUser = userMapper.selectById(userId);
        disabledUser.setEnabled(false);
        userMapper.updateById(disabledUser);
        assertThatThrownBy(() -> authService.login(new UserLoginDTO("20260004", "Password123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号已被停用");
    }
}
