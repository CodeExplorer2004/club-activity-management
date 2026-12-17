package edu.fjut.clubactivity.club.enums;



/** 社团成员在单个社团内的角色。与用户全局角色（RoleCode）相互独立。 */
public enum MemberRole {
    /** 普通成员：可报名活动、申请退出社团。 */
    MEMBER("MEMBER"),
    /** 社团负责人：可管理本社团、审批入社申请和执行签到；与 club_info.leader_user_id 对应。 */
    LEADER("LEADER");

    private final String code;

    MemberRole(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
