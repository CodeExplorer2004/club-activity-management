package edu.fjut.clubactivity.club.enums;



/** 入社申请审批状态。一个学生可对同一社团重复申请，但待审批时不能再提交新申请。 */
public enum JoinApplicationStatus {
    /** 待审批：已提交，等待社团负责人处理。 */
    PENDING("PENDING"),
    /** 已通过：审批通过时同步创建或激活社团成员关系。 */
    APPROVED("APPROVED"),
    /** 已驳回：负责人驳回申请，学生之后可以重新申请。 */
    REJECTED("REJECTED"),
    /** 已撤回：学生主动撤回待审申请，保留历史且可重新申请。 */
    WITHDRAWN("WITHDRAWN");

    private final String code;

    JoinApplicationStatus(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
