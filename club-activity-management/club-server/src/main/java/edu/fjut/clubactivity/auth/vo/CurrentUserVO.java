package edu.fjut.clubactivity.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "当前登录用户")
public record CurrentUserVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "学号", example = "2026010001")
        String studentNo,
        @Schema(description = "姓名")
        String realName,
        @Schema(description = "角色列表：STUDENT 学生，LEADER 负责人，ADMIN 管理员")
        List<String> roles) {
}
