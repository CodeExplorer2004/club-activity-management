package edu.fjut.clubactivity.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.entity.Role;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.entity.UserRole;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.RoleMapper;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import edu.fjut.clubactivity.user.service.UserQueryService;
import edu.fjut.clubactivity.user.vo.UserSummaryVO;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class UserQueryServiceImpl implements UserQueryService {
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;

    public UserQueryServiceImpl(UserMapper userMapper, UserRoleMapper userRoleMapper, RoleMapper roleMapper) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
    }

    /** 分页搜索用户；学号或姓名模糊匹配，keyword 为空时返回全部用户。 */
    @Override
    public PageResult<UserSummaryVO> search(String keyword, PageQuery page) {
        return query(keyword, page, false);
    }

    /** 分页查询社团负责人候选人；仅含启用且拥有学生角色的用户。 */
    @Override
    public PageResult<UserSummaryVO> leaderCandidates(String keyword, PageQuery page) {
        return query(keyword, page, true);
    }

    private PageResult<UserSummaryVO> query(String keyword, PageQuery page, boolean candidates) {
        LambdaQueryWrapper<User> query = Wrappers.<User>lambdaQuery()
                .orderByDesc(User::getCreatedAt).orderByDesc(User::getId);
        if (StringUtils.hasText(keyword)) {
            String normalized = keyword.trim();
            query.and(c -> c.like(User::getStudentNo, normalized).or().like(User::getRealName, normalized));
        }
        if (candidates) {
            query.eq(User::getEnabled, true).exists("""
                    select 1 from sys_user_role ur join sys_role r on r.id = ur.role_id
                    where ur.user_id = sys_user.id and r.role_code = {0}
                    """, RoleCode.STUDENT.code());
        }
        var result = PageResult.from(userMapper.selectPage(page.toPage(), query));
        if (result.records().isEmpty()) return new PageResult<>(List.of(), result.total(), result.page(), result.size());
        List<Long> ids = result.records().stream().map(User::getId).toList();
        Map<Long, String> roles = roleMapper.selectList(Wrappers.<Role>lambdaQuery().orderByAsc(Role::getId))
                .stream().collect(Collectors.toMap(Role::getId, Role::getRoleCode));
        Map<Long, List<String>> userRoles = new HashMap<>();
        userRoleMapper.selectList(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, ids).orderByAsc(UserRole::getRoleId))
                .forEach(relation -> userRoles.computeIfAbsent(relation.getUserId(), ignored -> new ArrayList<>())
                        .add(roles.get(relation.getRoleId())));
        return result.map(user -> new UserSummaryVO(user.getId(), user.getStudentNo(), user.getRealName(),
                Boolean.TRUE.equals(user.getEnabled()), userRoles.getOrDefault(user.getId(), List.of()), user.getCreatedAt(), user.getAvatarUrl()));
    }
}
