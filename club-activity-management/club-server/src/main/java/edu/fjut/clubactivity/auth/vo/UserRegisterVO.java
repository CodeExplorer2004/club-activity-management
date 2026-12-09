package edu.fjut.clubactivity.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/** 创建成功后返回的业务标识。 */
public record UserRegisterVO(@Schema(description = "创建记录 ID", example = "1") long userId) {
}
