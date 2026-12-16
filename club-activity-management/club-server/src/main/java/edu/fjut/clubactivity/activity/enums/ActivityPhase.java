package edu.fjut.clubactivity.activity.enums;



/**
 * 已通过审核活动的实时阶段，由当前业务时间与报名/活动时间边界计算得出。
 * 未通过审核的活动在接口中直接返回审核状态码，不使用本枚举。
 */
public enum ActivityPhase {
    /** 报名未开始：当前时间早于报名开始时间。 */
    NOT_OPEN("NOT_OPEN"),
    /** 报名中：当前时间落在报名开始至报名截止之间（含截止时刻）。 */
    REGISTRATION_OPEN("REGISTRATION_OPEN"),
    /** 待开始：报名已截止，但活动尚未开始。 */
    WAITING_START("WAITING_START"),
    /** 进行中：当前时间落在活动开始至活动结束之间（含结束时刻），仅此阶段可签到。 */
    IN_PROGRESS("IN_PROGRESS"),
    /** 已结束：当前时间晚于活动结束时间，不再允许签到。 */
    FINISHED("FINISHED");

    private final String code;

    ActivityPhase(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
