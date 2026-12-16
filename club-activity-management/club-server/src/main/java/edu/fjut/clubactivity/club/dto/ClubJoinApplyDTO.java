package edu.fjut.clubactivity.club.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 学生申请加入社团的请求；理由必填且不超过 500 字。 */
@Schema(description = "入社申请请求")
public record ClubJoinApplyDTO(
        @NotBlank(message = "申请理由不能为空")
        @Size(max = 500, message = "申请理由不能超过500个字符")
        @Schema(description = "入社申请理由")
        String reason) {
}
