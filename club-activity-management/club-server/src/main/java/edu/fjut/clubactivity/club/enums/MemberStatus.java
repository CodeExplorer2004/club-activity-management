package edu.fjut.clubactivity.club.enums;



/** 社团成员关系状态。退出或移除只把状态改为已离会，保留历史记录以支持重新申请和审计。 */
public enum MemberStatus {
    /** 在籍：仍在社团内，参与成员列表展示和负责人归属判断。 */
    ACTIVE("ACTIVE"),
    /** 已离会：主动退出或被负责人移除，不再参与社团管理，可重新申请加入。 */
    LEFT("LEFT");

    private final String code;

    MemberStatus(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
