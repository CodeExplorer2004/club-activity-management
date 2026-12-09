package edu.fjut.clubactivity.activity.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum ActivityAuditStatus {
    DRAFT("DRAFT"),
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"), CANCELLED("CANCELLED");

    private final String code;

    ActivityAuditStatus(String code) { this.code = code; }

    public String code() { return code; }
}
