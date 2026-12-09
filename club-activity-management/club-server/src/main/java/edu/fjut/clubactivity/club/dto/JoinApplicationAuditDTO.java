package edu.fjut.clubactivity.club.dto;

import edu.fjut.clubactivity.common.enums.AuditDecision;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "入社审批请求")
public record JoinApplicationAuditDTO(
        @NotNull(message = "审批决定不能为空")
        @Schema(description = "审批决定：APPROVE 通过，REJECT 驳回", allowableValues = {"APPROVE", "REJECT"})
        AuditDecision decision,

        @Size(max = 500, message = "审批理由不能超过500个字符")
        @Schema(description = "审批理由")
        String reason) {
}
