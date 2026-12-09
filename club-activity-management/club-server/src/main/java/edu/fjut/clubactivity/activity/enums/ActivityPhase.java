package edu.fjut.clubactivity.activity.enums;



/** 业务编码，数据库与接口编码保持稳定。 */
public enum ActivityPhase {
    NOT_OPEN("NOT_OPEN"),
    REGISTRATION_OPEN("REGISTRATION_OPEN"),
    WAITING_START("WAITING_START"),
    IN_PROGRESS("IN_PROGRESS"),
    FINISHED("FINISHED");

    private final String code;

    ActivityPhase(String code) { this.code = code; }

    public String code() { return code; }
}
