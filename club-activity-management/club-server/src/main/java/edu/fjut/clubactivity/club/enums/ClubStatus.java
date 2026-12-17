package edu.fjut.clubactivity.club.enums;



/** 社团启用与停用状态，停用保留历史业务记录。 */
public enum ClubStatus {
    /** 启用中：仅处于此状态的社团对学生公开、可申请加入，也才允许创建和提交活动。 */
    ACTIVE("ACTIVE"),
    /** 停用后隐藏社团并停止负责人管理。 */
    DISABLED("DISABLED");

    private final String code;

    ClubStatus(String code) { this.code = code; }

    /** 返回数据库与接口使用的稳定编码。 */
    public String code() { return code; }
}
