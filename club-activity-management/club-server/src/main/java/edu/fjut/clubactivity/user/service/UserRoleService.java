package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.user.enums.RoleCode;

public interface UserRoleService {
    boolean hasRole(long userId, RoleCode role);
    void grantIfAbsent(long userId, RoleCode role);
    void revoke(long userId, RoleCode role);
}
