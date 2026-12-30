package edu.fjut.clubactivity.common;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotRoleException;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;


/** 集中把后端异常转换为前端可读的统一响应。 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException exception) {
        return ResponseEntity.status(exception.getErrorCode().status())
                .body(Result.failure(exception.getErrorCode(), exception.getMessage()));
    }

    @ExceptionHandler(NotLoginException.class)
    public ResponseEntity<Result<Void>> handleNotLogin(NotLoginException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Result.failure(ErrorCode.UNAUTHORIZED, "登录状态已失效，请重新登录"));
    }

    @ExceptionHandler(NotRoleException.class)
    public ResponseEntity<Result<Void>> handleNotRole(NotRoleException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Result.failure(ErrorCode.FORBIDDEN, "当前账号没有执行此操作的角色"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(MethodArgumentNotValidException exception) {
        // 类型转换失败的 defaultMessage 是转换器原文，会带出 Java 类型名，只暴露规则校验的提示。
        // defaultMessage 可能为 null，而 findFirst 遇到 null 元素会抛 NPE，故先滤掉。
        String message = exception.getBindingResult().getFieldErrors().stream()
                .filter(error -> !error.isBindingFailure())
                .map(FieldError::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("请求参数类型、范围或格式不正确");
        return ResponseEntity.badRequest().body(Result.failure(ErrorCode.BAD_REQUEST, message));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Void>> handleConstraint(ConstraintViolationException exception) {
        return ResponseEntity.badRequest().body(Result.failure(ErrorCode.BAD_REQUEST, "请求参数不正确"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadableMessage(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(Result.failure(ErrorCode.BAD_REQUEST, "请求 JSON 格式或字段类型不正确"));
    }

    @ExceptionHandler({org.springframework.web.multipart.support.MissingServletRequestPartException.class,
            org.springframework.web.multipart.MultipartException.class, TypeMismatchException.class, BindException.class,
            ServletRequestBindingException.class})
    public ResponseEntity<Result<Void>> handleRequestParameters(Exception exception) {
        return ResponseEntity.badRequest().body(Result.failure(ErrorCode.BAD_REQUEST, "请求参数类型、范围或格式不正确"));
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class, HttpMediaTypeNotAcceptableException.class,
            NoResourceFoundException.class, NoHandlerFoundException.class,
            HandlerMethodValidationException.class})
    public ResponseEntity<Result<Void>> handleHttpProtocol(Exception exception) {
        ErrorResponse error = (ErrorResponse) exception;
        int status = error.getStatusCode().value();
        return ResponseEntity.status(error.getStatusCode()).headers(error.getHeaders())
                .body(Result.failure(status, HttpStatus.valueOf(status).getReasonPhrase()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> handleUploadSize(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Result.failure(413, "上传过大，活动资料限10MB，头像和社团Logo限2MB"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleUnexpected(Exception exception) {
        // 异常消息可能携带 SQL 参数、密码或 token，仅记录异常类型和代码位置。
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String sqlState = cause instanceof SQLException sql ? sql.getSQLState() : null;
            Integer vendorCode = cause instanceof SQLException sql ? sql.getErrorCode() : null;
            log.error("服务器异常链，类型={}，SQLState={}，数据库错误码={}，堆栈={}",
                    cause.getClass().getName(), sqlState, vendorCode, cause.getStackTrace());
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.failure(ErrorCode.INTERNAL_ERROR, "服务器内部错误"));
    }
}
