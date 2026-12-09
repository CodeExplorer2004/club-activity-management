package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.user.entity.Role;
import edu.fjut.clubactivity.user.entity.UserRole;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.RoleMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import edu.fjut.clubactivity.user.service.impl.UserRoleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserRoleConflictTest {
    @Test
    void concurrentGrantRemainsIdempotentEvenWhenSnapshotCannotSeeOtherTransaction() {
        RoleMapper roles = mock(RoleMapper.class);
        UserRoleMapper relations = mock(UserRoleMapper.class);
        Role leader = new Role();
        leader.setId(2L);
        when(roles.selectOne(any())).thenReturn(leader);
        // 两次普通读取均代表同一事务快照；唯一键检查能够看到并发提交的关系。
        when(relations.countRole(7L, "LEADER")).thenReturn(0);
        when(relations.insert(any(UserRole.class))).thenThrow(new DuplicateKeyException("user_id,role_id"));
        var service = new UserRoleServiceImpl(roles, relations);
        assertThatCode(() -> service.grantIfAbsent(7L, RoleCode.LEADER)).doesNotThrowAnyException();
    }

    @Test
    void foreignKeyFailureIsNotTreatedAsExistingRole() {
        RoleMapper roles = mock(RoleMapper.class);
        UserRoleMapper relations = mock(UserRoleMapper.class);
        Role leader = new Role();
        leader.setId(2L);
        when(roles.selectOne(any())).thenReturn(leader);
        when(relations.insert(any(UserRole.class))).thenThrow(new DataIntegrityViolationException("foreign key"));
        var service = new UserRoleServiceImpl(roles, relations);
        assertThatThrownBy(() -> service.grantIfAbsent(7L, RoleCode.LEADER))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
