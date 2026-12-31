package edu.fjut.clubactivity.club.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/** 社团展示对象；公开接口只返回启用中的社团。 */
@Schema(description = "社团信息")
public record ClubVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "社团名称")
        String name,
        @Schema(description = "社团简介")
        String description,
        @Schema(description = "社团负责人用户 ID")
        long leaderUserId,
        @Schema(description = "社团状态：ACTIVE 启用、DISABLED 停用")
        String status,
        /** 社团 Logo 的同源相对 URL，未设置时为空。 */
        String logoUrl) {
}
