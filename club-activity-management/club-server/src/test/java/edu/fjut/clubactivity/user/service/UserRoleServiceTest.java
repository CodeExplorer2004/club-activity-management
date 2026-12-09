package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserRoleServiceTest {
    @Autowired private AuthService authService;
    @Autowired private UserRoleService roles;
    @Autowired private UserRoleMapper userRoleMapper;

    @Test
    void grantingRoleTwiceCreatesOneRelationAndKeepsExistingRoles() {
        long userId = authService.register(new UserRegisterDTO("2026123001", "role student", "Password123"));
        assertThat(roles.hasRole(userId, RoleCode.LEADER)).isFalse();
        roles.grantIfAbsent(userId, RoleCode.LEADER);
        roles.grantIfAbsent(userId, RoleCode.LEADER);
        assertThat(roles.hasRole(userId, RoleCode.STUDENT)).isTrue();
        assertThat(roles.hasRole(userId, RoleCode.LEADER)).isTrue();
        assertThat(userRoleMapper.countRole(userId, "LEADER")).isEqualTo(1);
    }
}
