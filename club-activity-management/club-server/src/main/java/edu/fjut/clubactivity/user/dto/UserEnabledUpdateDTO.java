package edu.fjut.clubactivity.user.dto;
import jakarta.validation.constraints.NotNull;
/** 管理员修改账号状态。 */
public record UserEnabledUpdateDTO(@NotNull(message = "账号状态不能为空") Boolean enabled) {}
