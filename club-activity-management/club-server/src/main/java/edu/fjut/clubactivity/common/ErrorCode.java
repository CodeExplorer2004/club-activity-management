package edu.fjut.clubactivity.common;

import org.springframework.http.HttpStatus;

/** 当前协议中失败 code 与 HTTP 状态码一致；成功仍由 Result 固定使用 0。 */
public enum ErrorCode {
    /** 请求参数校验失败或业务规则不满足。 */
    BAD_REQUEST(HttpStatus.BAD_REQUEST),
    /** 未登录、登录已失效或凭据无效。 */
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    /** 已登录但角色或数据归属不允许执行该操作。 */
    FORBIDDEN(HttpStatus.FORBIDDEN),
    /** 请求的资源不存在，或对当前用户不可见。 */
    NOT_FOUND(HttpStatus.NOT_FOUND),
    /** 未预期的服务端异常，统一兜底且不向外部暴露内部细节。 */
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    /** 返回与 HTTP 状态码一致的业务 code。 */
    public int code() {
        return status.value();
    }

    /** 返回对应的 HTTP 状态码。 */
    public HttpStatus status() {
        return status;
    }
}
