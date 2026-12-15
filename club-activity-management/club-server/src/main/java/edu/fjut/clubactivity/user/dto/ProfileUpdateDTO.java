package edu.fjut.clubactivity.user.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** 修改本人姓名请求，姓名必填且不超过 64 字。 */
public record ProfileUpdateDTO(@NotBlank(message = "姓名不能为空") @Size(max = 64, message = "姓名不能超过64字") String realName) {}
