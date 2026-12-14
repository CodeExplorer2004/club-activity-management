package edu.fjut.clubactivity.club.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum MemberStatus {
    ACTIVE("ACTIVE"), LEFT("LEFT");

    private final String code;

    MemberStatus(String code) { this.code = code; }

    public String code() { return code; }
}
