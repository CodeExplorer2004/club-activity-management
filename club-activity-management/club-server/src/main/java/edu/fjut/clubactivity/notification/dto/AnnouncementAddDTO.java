package edu.fjut.clubactivity.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 发布纯文本公告。发布人和身份由服务端确定。 */
public record AnnouncementAddDTO(
        @NotBlank(message = "公告标题不能为空") @Size(max = 120, message = "公告标题不能超过120个字符") String title,
        @NotBlank(message = "公告正文不能为空") @Size(max = 2000, message = "公告正文不能超过2000个字符") String content,
        @Schema(description = "目标社团 ID，管理员省略时面向全校")
        @Positive(message = "社团ID必须为正数") Long clubId) {}
