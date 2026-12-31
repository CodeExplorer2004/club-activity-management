package edu.fjut.clubactivity.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 当前登录用户信息；roles 为全局角色编码列表，用于前端菜单与路由权限判断。 */
@Schema(description = "当前登录用户")
public record CurrentUserVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "学号", example = "2026010001")
        String studentNo,
        @Schema(description = "姓名")
        String realName,
        @Schema(description = "角色列表：STUDENT 学生，LEADER 负责人，ADMIN 管理员")
        List<String> roles,
        /** 本人头像的同源相对 URL，未设置时为空。 */
        String avatarUrl) {
}
