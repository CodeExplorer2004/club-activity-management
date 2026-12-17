package edu.fjut.clubactivity.club.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 管理员创建社团的请求；负责人必须是已启用且拥有学生角色的用户。 */
@Schema(description = "创建社团请求")
public record ClubAddDTO(
        @NotBlank(message = "社团名称不能为空")
        @Size(max = 100, message = "社团名称不能超过100个字符")
        @Schema(description = "社团名称")
        String name,

        @NotBlank(message = "社团简介不能为空")
        @Size(max = 1000, message = "社团简介不能超过1000个字符")
        @Schema(description = "社团简介")
        String description,

        @NotNull(message = "必须指定社团负责人")
        @Schema(description = "社团负责人用户 ID")
        @Positive(message = "负责人用户ID必须为正数")
        Long leaderUserId) {
}
