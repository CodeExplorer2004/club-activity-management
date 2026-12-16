package edu.fjut.clubactivity.activity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 学生提交活动评价的请求；评分范围 1 到 5，评价内容可选。 */
@Schema(description = "活动评价请求")
public record ActivityReviewAddDTO(
        @NotNull(message = "评分不能为空")
        @Min(value = 1, message = "评分必须在1到5之间")
        @Max(value = 5, message = "评分必须在1到5之间")
        @Schema(description = "评分，1 到 5 分")
        Integer score,
        @Schema(description = "评价内容")
        @Size(max = 1000, message = "评价内容不能超过1000个字符") String content) {
}
