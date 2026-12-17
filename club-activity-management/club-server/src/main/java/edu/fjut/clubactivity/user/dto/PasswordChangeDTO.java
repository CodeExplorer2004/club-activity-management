package edu.fjut.clubactivity.user.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
/** 修改密码请求，新密码须为 8 到 32 位且同时包含字母和数字。 */
public record PasswordChangeDTO(
        @NotBlank(message = "原密码不能为空") String oldPassword,
        @NotBlank(message = "新密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,32}$", message = "新密码必须为8到32位，并同时包含字母和数字") String newPassword) {
    /** 返回脱敏字符串，防止新旧密码被日志或异常信息打印出来。 */
    @Override
    public String toString() { return "PasswordChangeDTO[sensitive fields redacted]"; }
}
