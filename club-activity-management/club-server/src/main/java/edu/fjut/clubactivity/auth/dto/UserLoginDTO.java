package edu.fjut.clubactivity.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** 学号密码登录请求；toString 脱敏，避免密码进入日志。 */
@Schema(description = "用户登录请求")
public record UserLoginDTO(
        @Schema(description = "学号", example = "2026010001")
        @NotBlank(message = "学号不能为空") String studentNo,
        @Schema(description = "密码", example = "Password123", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "密码不能为空") String password) {
    /** 返回脱敏字符串，防止密码字段被日志或异常信息打印出来。 */
    @Override
    public String toString() {
        return "UserLoginDTO[sensitive fields redacted]";
    }
}
