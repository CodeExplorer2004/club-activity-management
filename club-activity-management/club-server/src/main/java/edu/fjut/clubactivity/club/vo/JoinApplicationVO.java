package edu.fjut.clubactivity.club.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 入社申请展示对象，包含申请人信息、申请理由与负责人审批结果。 */
@Schema(description = "入社申请信息")
public record JoinApplicationVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "社团 ID")
        long clubId,
        @Schema(description = "社团名称")
        String clubName,
        @Schema(description = "用户 ID")
        long userId,
        @Schema(description = "学号", example = "2026010001")
        String studentNo,
        @Schema(description = "姓名")
        String realName,
        @Schema(description = "入社申请理由")
        String applyReason,
        @Schema(description = "申请状态：PENDING 待审批，APPROVED 通过，REJECTED 驳回，WITHDRAWN 已撤回")
        String status,
        @Schema(description = "审批理由")
        String reviewReason,
        @Schema(description = "创建时间", example = "2026-12-10T14:00:00")
        LocalDateTime createdAt) {
}
