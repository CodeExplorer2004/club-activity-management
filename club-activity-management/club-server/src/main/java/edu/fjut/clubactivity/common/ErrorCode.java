package edu.fjut.clubactivity.common;

import org.springframework.http.HttpStatus;

/** 当前协议中失败 code 与 HTTP 状态码一致；成功仍由 Result 固定使用 0。 */
public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public int code() {
        return status.value();
    }

    public HttpStatus status() {
        return status;
    }
}
