package edu.fjut.clubactivity.user.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.service.UserQueryService;
import edu.fjut.clubactivity.user.vo.UserSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理员-用户查询", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserQueryService userQueryService;

    public AdminUserController(UserQueryService userQueryService) {
        this.userQueryService = userQueryService;
    }

    @GetMapping
    @Operation(summary = "按学号或姓名查询用户")
    public Result<PageResult<UserSummaryVO>> search(
            @Parameter(description = "学号或姓名关键字，留空查询全部用户")
            @RequestParam(required = false, defaultValue = "") String keyword,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(userQueryService.search(keyword, page));
    }
    @GetMapping("/leader-candidates")
    @Operation(summary = "查询已启用的学生负责人候选人")
    public Result<PageResult<UserSummaryVO>> leaderCandidates(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(userQueryService.leaderCandidates(keyword, page));
    }

}
