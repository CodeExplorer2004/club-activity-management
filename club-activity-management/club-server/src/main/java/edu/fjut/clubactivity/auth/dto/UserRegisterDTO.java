package edu.fjut.clubactivity.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 学生注册请求；密码需满足 8-32 位并包含字母和数字，toString 脱敏避免进入日志。 */
@Schema(description = "学生注册请求")
public record UserRegisterDTO(
        @NotBlank(message = "学号不能为空")
        @Pattern(regexp = "^\\d{10}$", message = "学号必须是10位数字")
        @Schema(description = "学号", example = "2026010001")
        String studentNo,

        @NotBlank(message = "姓名不能为空")
        @Size(max = 64, message = "姓名长度不能超过64位")
        @Schema(description = "姓名")
        String realName,

        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,32}$",
                message = "密码必须为8到32位，并同时包含字母和数字")
        @Schema(description = "密码", example = "Password123", accessMode = Schema.AccessMode.WRITE_ONLY)
        String password) {
    /** 返回脱敏字符串，防止密码字段被日志或异常信息打印出来。 */
    @Override
    public String toString() {
        return "UserRegisterDTO[sensitive fields redacted]";
    }
}
