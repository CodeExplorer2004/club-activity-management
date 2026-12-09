package edu.fjut.clubactivity.club.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum MemberRole {
    MEMBER("MEMBER"),
    LEADER("LEADER");

    private final String code;

    MemberRole(String code) { this.code = code; }

    public String code() { return code; }
}
