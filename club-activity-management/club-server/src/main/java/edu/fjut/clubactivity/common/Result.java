package edu.fjut.clubactivity.common;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 前后端统一响应结构。
 *
 * <p>业务成功固定使用 code=0。前端因此不需要根据每个接口猜测成功格式，
 * 也能统一处理登录失效、权限不足和参数错误。</p>
 */
@Schema(description = "统一响应结果")
public record Result<T>(
        @Schema(description = "业务状态码，0 表示成功", example = "0") int code,
        @Schema(description = "结果说明", example = "success") String message,
        @Schema(description = "业务数据，无数据时省略") T data) {

    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    public static Result<Void> success() {
        return new Result<>(0, "success", null);
    }

    public static <T> Result<T> failure(int code, String message) {
        return new Result<>(code, message, null);
    }

    public static <T> Result<T> failure(ErrorCode error, String message) {
        return failure(error.code(), message);
    }
}
