package edu.fjut.clubactivity.common.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum AuditDecision {
    APPROVE("APPROVE"),
    REJECT("REJECT");

    private final String code;

    AuditDecision(String code) { this.code = code; }

    @com.fasterxml.jackson.annotation.JsonValue
    public String code() { return code; }
}
