package edu.fjut.clubactivity.activity.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum RegistrationStatus {
    REGISTERED("REGISTERED"),
    CANCELLED("CANCELLED"),
    CHECKED_IN("CHECKED_IN");

    private final String code;

    RegistrationStatus(String code) { this.code = code; }

    public String code() { return code; }
}
