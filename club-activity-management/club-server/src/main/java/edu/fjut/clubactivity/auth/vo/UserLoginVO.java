package edu.fjut.clubactivity.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/** 登录成功后的令牌与用户信息；toString 脱敏，避免 token 被打印到日志。 */
@Schema(description = "登录结果")
public record UserLoginVO(
        @Schema(description = "令牌请求头名称")
        String tokenName,
        @Schema(description = "登录令牌值")
        String tokenValue,
        @Schema(description = "登录用户信息")
        CurrentUserVO user) {
    /** 返回脱敏字符串，防止登录令牌被日志或异常信息打印出来。 */
    @Override
    public String toString() {
        return "UserLoginVO[sensitive fields redacted]";
    }
}
