package edu.fjut.clubactivity.club.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/** 管理端社团列表可展示负责人身份；该 DTO 不用于匿名公共接口。 */
@Schema(description = "管理端社团信息")
public record AdminClubVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "社团名称")
        String name,
        @Schema(description = "社团简介")
        String description,
        @Schema(description = "社团负责人用户 ID")
        long leaderUserId,
        @Schema(description = "负责人学号")
        String leaderStudentNo,
        @Schema(description = "负责人姓名")
        String leaderName,
        @Schema(description = "社团状态：ACTIVE 启用、DISABLED 停用")
        String status,
        /** 社团 Logo 的同源相对 URL，管理端仅展示，不据此获得修改权限。 */
        String logoUrl) {
}
