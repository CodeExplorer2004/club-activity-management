package edu.fjut.clubactivity.activity.enums;



/** 活动审核状态。编码持久化到数据库并直接返回给前端，重命名会造成历史数据与接口不兼容。 */
public enum ActivityAuditStatus {
    /** 草稿：负责人新建或撤回后的状态，尚未进入审核队列，仅负责人可见。 */
    DRAFT("DRAFT"),
    /** 待审核：负责人已提交，等待管理员通过或驳回。 */
    PENDING("PENDING"),
    /** 已通过：审核通过并对学生公开可见，活动阶段由时间决定。 */
    APPROVED("APPROVED"),
    /** 已驳回：管理员驳回，负责人可修改后重新提交审核。 */
    REJECTED("REJECTED"),
    /** 已取消：负责人主动取消尚未开始的活动，保留记录并同步取消有效报名。 */
    CANCELLED("CANCELLED");

    private final String code;

    ActivityAuditStatus(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
