package edu.fjut.clubactivity.activity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 已有通过或驳回记录，不包含提交、撤回等操作。 */
public record ActivityAuditVO(
        @Schema(description = "审核记录ID") long id,
        @Schema(description = "审核结论APPROVE或REJECT") String decision,
        @Schema(description = "审核理由，可为空") String reason,
        @Schema(description = "实际审核时间") LocalDateTime auditedAt,
        @Schema(description = "审核人的当前姓名，并非历史姓名快照") String auditorName) {
}
