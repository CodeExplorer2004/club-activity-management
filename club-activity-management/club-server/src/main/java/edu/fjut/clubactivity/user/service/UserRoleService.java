package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.user.enums.RoleCode;

/** 用户全局角色管理：角色判断、幂等授予和撤销。 */
public interface UserRoleService {
    /** 判断用户是否拥有指定角色。 */
    boolean hasRole(long userId, RoleCode role);

    /** 幂等授予用户指定角色，已存在时忽略。 */
    void grantIfAbsent(long userId, RoleCode role);

    /** 撤销用户指定角色。 */
    void revoke(long userId, RoleCode role);
}
