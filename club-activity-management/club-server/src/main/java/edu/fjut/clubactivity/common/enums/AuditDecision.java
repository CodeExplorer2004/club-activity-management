package edu.fjut.clubactivity.common.enums;



/** 审批决定，供活动审核和入社申请审批共用；编码持久化到审核/审批记录中。 */
public enum AuditDecision {
    /** 通过：活动进入已通过状态，或入社申请通过后激活成员身份。 */
    APPROVE("APPROVE"),
    /** 驳回：需填写理由，活动可修改后重提，学生可重新申请入社。 */
    REJECT("REJECT");

    private final String code;

    AuditDecision(String code) { this.code = code; }

    /** 返回请求及数据库使用的稳定编码，并作为 JSON 序列化值。 */
    @com.fasterxml.jackson.annotation.JsonValue
    public String code() { return code; }
}
