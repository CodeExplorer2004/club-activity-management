package edu.fjut.clubactivity.club.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/** 创建成功后返回的业务标识。 */
public record JoinApplicationAddVO(@Schema(description = "创建记录 ID", example = "1") long applicationId) {
}
