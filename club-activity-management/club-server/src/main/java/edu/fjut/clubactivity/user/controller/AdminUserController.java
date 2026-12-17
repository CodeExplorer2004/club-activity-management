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
import edu.fjut.clubactivity.user.service.UserAccountService;
import edu.fjut.clubactivity.user.dto.UserEnabledUpdateDTO;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理员用户查询接口，用于选择社团负责人等管理操作。 */
@Tag(name = "管理员-用户查询", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserQueryService userQueryService;

    private final UserAccountService accounts;

    public AdminUserController(UserQueryService userQueryService, UserAccountService accounts) {
        this.accounts = accounts;
        this.userQueryService = userQueryService;
    }

    /** 管理员封禁或解封指定账号。 */
    @PatchMapping("/{userId}/enabled")
    @Operation(summary = "封禁或解封用户")
    public Result<Void> changeEnabled(@PathVariable @Positive long userId, @Valid @RequestBody UserEnabledUpdateDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        accounts.changeEnabled(userId, request.enabled(), StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    /** 按学号或姓名关键字分页搜索用户，关键字为空时返回全部用户。 */
    @GetMapping
    @Operation(summary = "按学号或姓名查询用户")
    public Result<PageResult<UserSummaryVO>> search(
            @Parameter(description = "学号或姓名关键字，留空查询全部用户")
            @RequestParam(required = false, defaultValue = "") String keyword,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(userQueryService.search(keyword, page));
    }
    /** 分页查询已启用且仍具备学生角色的用户，作为社团负责人候选人。 */
    @GetMapping("/leader-candidates")
    @Operation(summary = "查询已启用的学生负责人候选人")
    public Result<PageResult<UserSummaryVO>> leaderCandidates(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(userQueryService.leaderCandidates(keyword, page));
    }

}
