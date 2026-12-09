package edu.fjut.clubactivity.auth.security;

import cn.dev33.satoken.stp.StpInterface;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/** 将数据库角色提供给 Sa-Token 的角色校验机制。 */
@Component
public class SaTokenRoleProvider implements StpInterface {

    private final UserRoleMapper userRoleMapper;

    public SaTokenRoleProvider(UserRoleMapper userRoleMapper) {
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // MVP 只使用角色鉴权；细粒度权限可在后续迭代从权限表加载。
        return List.of();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return userRoleMapper.selectRoleCodes(Long.parseLong(loginId.toString()));
    }
}
