package edu.fjut.clubactivity.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

/** 管理员查询用户时使用的安全摘要，不包含密码哈希。 */
@Schema(description = "用户摘要")
public record UserSummaryVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "学号", example = "2026010001")
        String studentNo,
        @Schema(description = "姓名")
        String realName,
        @Schema(description = "账号是否启用")
        boolean enabled,
        @Schema(description = "角色列表：STUDENT 学生，LEADER 负责人，ADMIN 管理员")
        List<String> roles,
        @Schema(description = "创建时间", example = "2026-12-10T14:00:00")
        LocalDateTime createdAt,
        /** 用户头像的同源相对 URL，不包含上传目录的物理路径。 */
        String avatarUrl) {
}
