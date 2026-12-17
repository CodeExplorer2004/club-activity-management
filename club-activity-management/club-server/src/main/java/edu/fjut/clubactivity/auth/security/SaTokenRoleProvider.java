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

    /** 当前项目只做角色鉴权，不返回细粒度权限。 */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // MVP 只使用角色鉴权；细粒度权限可在后续迭代从权限表加载。
        return List.of();
    }

    /** 从用户角色关系表读取该登录用户的全局角色编码，供 Sa-Token 角色校验使用。 */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return userRoleMapper.selectRoleCodes(Long.parseLong(loginId.toString()));
    }
}
