package edu.fjut.clubactivity.activity.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record ActivityCancelDTO(@NotBlank(message = "取消原因不能为空") @Size(max = 500) String reason) {}
