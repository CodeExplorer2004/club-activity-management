package edu.fjut.clubactivity.activity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** 负责人创建或修改活动的请求；时间必须满足报名开始 < 报名截止 < 活动开始 < 活动结束。 */
@Schema(description = "创建或修改活动请求")
public record ActivityAddDTO(
        @Schema(description = "社团 ID")
        @NotNull(message = "所属社团不能为空") @jakarta.validation.constraints.Positive(message = "社团ID必须为正数") Long clubId,
        @Schema(description = "活动标题")
        @NotBlank(message = "活动标题不能为空") @Size(max = 120) String title,
        @Schema(description = "活动简介")
        @NotBlank(message = "活动简介不能为空") @Size(max = 2000) String description,
        @Schema(description = "活动地点")
        @NotBlank(message = "活动地点不能为空") @Size(max = 200) String location,
        @Schema(description = "活动人数上限")
        @NotNull(message = "人数上限不能为空") @Min(value = 1, message = "人数上限至少为1") Integer capacity,
        @Schema(description = "报名开始时间（Asia/Shanghai）", example = "2026-12-08T08:00:00")
        @NotNull(message = "报名开始时间不能为空") LocalDateTime signupStartAt,
        @Schema(description = "报名截止时间（Asia/Shanghai）", example = "2026-12-09T18:00:00")
        @NotNull(message = "报名截止时间不能为空") LocalDateTime signupEndAt,
        @Schema(description = "活动开始时间（Asia/Shanghai）", example = "2026-12-10T14:00:00")
        @NotNull(message = "活动开始时间不能为空") LocalDateTime startAt,
        @Schema(description = "活动结束时间（Asia/Shanghai）", example = "2026-12-10T17:00:00")
        @NotNull(message = "活动结束时间不能为空") LocalDateTime endAt) {
}
