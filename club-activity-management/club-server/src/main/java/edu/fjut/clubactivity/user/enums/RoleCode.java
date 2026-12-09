package edu.fjut.clubactivity.user.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum RoleCode {
    STUDENT("STUDENT"),
    LEADER("LEADER"),
    ADMIN("ADMIN");

    private final String code;

    RoleCode(String code) { this.code = code; }

    public String code() { return code; }
}
