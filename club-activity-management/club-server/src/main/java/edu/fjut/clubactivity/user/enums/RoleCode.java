package edu.fjut.clubactivity.user.enums;



/** 用户全局角色编码。学生注册时默认授予 STUDENT，负责人和管理员角色由业务流程授予。 */
public enum RoleCode {
    /** 普通学生：注册后的默认角色，可申请入社、报名的学生身份。 */
    STUDENT("STUDENT"),
    /** 社团负责人：被管理员设为某社团负责人时授予，可管理负责的社团。 */
    LEADER("LEADER"),
    /** 系统管理员：管理社团、审核活动和查看全局统计。 */
    ADMIN("ADMIN");

    private final String code;

    RoleCode(String code) { this.code = code; }

    /** 返回数据库角色表与权限校验使用的稳定编码。 */
    public String code() { return code; }
}
