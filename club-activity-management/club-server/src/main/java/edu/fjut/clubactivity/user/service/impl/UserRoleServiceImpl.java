package edu.fjut.clubactivity.user.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.user.entity.Role;
import edu.fjut.clubactivity.user.entity.UserRole;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.RoleMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import edu.fjut.clubactivity.user.service.UserRoleService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class UserRoleServiceImpl implements UserRoleService {
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;

    public UserRoleServiceImpl(RoleMapper roleMapper, UserRoleMapper userRoleMapper) {
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    /** 判断用户是否拥有指定角色。 */
    @Override
    public boolean hasRole(long userId, RoleCode role) {
        return userRoleMapper.countRole(userId, role.code()) > 0;
    }

    /** 撤销用户指定角色关系。 */
    @Override
    public void revoke(long userId, RoleCode role) {
        userRoleMapper.delete(Wrappers.<UserRole>lambdaQuery().eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, requireRole(role).getId()));
    }

    private Role requireRole(RoleCode code) {
        Role role = roleMapper.selectOne(Wrappers.<Role>lambdaQuery().eq(Role::getRoleCode, code.code()));
        if (role == null) throw new IllegalStateException("缺少系统角色：" + code.code());
        return role;
    }

    /** 幂等授予角色；并发插入触发唯一约束时视为已存在而忽略。 */
    @Override
    public void grantIfAbsent(long userId, RoleCode code) {
        if (hasRole(userId, code)) return;
        UserRole relation = new UserRole();
        relation.setUserId(userId);
        relation.setRoleId(requireRole(code).getId());
        try {
            userRoleMapper.insert(relation);
        } catch (DuplicateKeyException exception) {
            // 新关系的主键由数据库生成，此处唯一冲突表示(user_id,role_id)已存在。
            // 无需通过事务快照再次读取；外键等其他完整性错误继续向外抛出。
        }
    }
}
