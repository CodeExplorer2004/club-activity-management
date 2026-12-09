package edu.fjut.clubactivity.club.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum JoinApplicationStatus {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    private final String code;

    JoinApplicationStatus(String code) { this.code = code; }

    public String code() { return code; }
}
