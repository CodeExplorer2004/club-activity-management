package edu.fjut.clubactivity.activity.enums;



/** 活动报名记录状态。编码持久化到数据库并直接返回给前端。 */
public enum RegistrationStatus {
    /** 有效报名：已占用名额，可被签到，也可由学生本人或负责人取消活动时取消。 */
    REGISTERED("REGISTERED"),
    /** 已取消：学生主动取消或活动被取消后的状态，不再计入有效报名。 */
    CANCELLED("CANCELLED"),
    /** 已签到：活动进行期间由负责人签到确认，不能再次签到。 */
    CHECKED_IN("CHECKED_IN");

    private final String code;

    RegistrationStatus(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
