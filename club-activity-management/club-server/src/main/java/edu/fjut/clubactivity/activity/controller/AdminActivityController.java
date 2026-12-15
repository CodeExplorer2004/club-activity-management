package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.ActivityVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员活动审核接口，每个方法均显式校验 ADMIN 角色，不依赖路径层面的拦截。 */
@Tag(name = "管理员-活动审核", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/admin/activities")
public class AdminActivityController {

    private final ActivityService activityService;

    public AdminActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 分页查询待审核的活动申请。 */
    @GetMapping("/pending")
    @Operation(summary = "获取待审核活动列表")
    public Result<PageResult<ActivityVO>> pending(@Valid PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(activityService.listPending(page));
    }

    /** 对指定活动给出通过或驳回结论，审核人取自当前登录用户。 */
    @PatchMapping("/{id}/decision")
    @Operation(summary = "审核活动")
    public Result<Void> decide(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long id,
                                    @Valid @RequestBody ActivityAuditDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        activityService.decide(id, StpUtil.getLoginIdAsLong(), request);
        return Result.success();
    }
}
