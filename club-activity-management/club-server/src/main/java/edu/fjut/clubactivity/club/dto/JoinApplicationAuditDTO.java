package edu.fjut.clubactivity.club.dto;

import edu.fjut.clubactivity.common.enums.AuditDecision;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 负责人审批入社申请的请求；驳回时理由必填，通过时理由可省略。 */
@Schema(description = "入社审批请求")
public record JoinApplicationAuditDTO(
        @NotNull(message = "审批决定不能为空")
        @Schema(description = "审批决定：APPROVE 通过，REJECT 驳回", allowableValues = {"APPROVE", "REJECT"})
        AuditDecision decision,

        @Size(max = 500, message = "审批理由不能超过500个字符")
        @Schema(description = "审批理由")
        String reason) {
}
