package edu.fjut.clubactivity.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "登录结果")
public record UserLoginVO(
        @Schema(description = "令牌请求头名称")
        String tokenName,
        @Schema(description = "登录令牌值")
        String tokenValue,
        @Schema(description = "登录用户信息")
        CurrentUserVO user) {
    @Override
    public String toString() {
        return "UserLoginVO[sensitive fields redacted]";
    }
}
