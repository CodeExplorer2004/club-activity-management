package edu.fjut.clubactivity.activity.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** 取消活动请求，取消原因必填且不超过 500 字。 */
public record ActivityCancelDTO(@NotBlank(message = "取消原因不能为空") @Size(max = 500) String reason) {}
