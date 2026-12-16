package edu.fjut.clubactivity.activity.dto;

import edu.fjut.clubactivity.common.enums.AuditDecision;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 管理员审核活动的请求；驳回时理由必填，通过时理由可省略。 */
@Schema(description = "活动审核请求")
public record ActivityAuditDTO(
        @NotNull(message = "审批决定不能为空")
        @Schema(description = "审批决定：APPROVE 通过，REJECT 驳回", allowableValues = {"APPROVE", "REJECT"})
        AuditDecision decision,
        @Schema(description = "审批理由")
        @Size(max = 500, message = "审批理由不能超过500个字符") String reason) {
}
