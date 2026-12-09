package edu.fjut.clubactivity.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "用户登录请求")
public record UserLoginDTO(
        @Schema(description = "学号", example = "2026010001")
        @NotBlank(message = "学号不能为空") String studentNo,
        @Schema(description = "密码", example = "Password123", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "密码不能为空") String password) {
    @Override
    public String toString() {
        return "UserLoginDTO[sensitive fields redacted]";
    }
}
