package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityCancelDTO;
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
import edu.fjut.clubactivity.activity.vo.ActivityAddVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "负责人-活动管理", description = "需要 LEADER 角色，仅管理本人负责社团的活动")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/leader/activities")
public class LeaderActivityController {

    private final ActivityService activityService;

    public LeaderActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    @Operation(summary = "获取所负责社团的活动")
    public Result<PageResult<ActivityVO>> list(@Valid PageQuery page, @RequestParam(defaultValue = "ALL") String phase) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(activityService.listForLeader(StpUtil.getLoginIdAsLong(), page, phase));
    }

    @PostMapping
    @Operation(summary = "创建活动草稿")
    public Result<ActivityAddVO> create(@Valid @RequestBody ActivityAddDTO request) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        long id = activityService.create(StpUtil.getLoginIdAsLong(), request);
        return Result.success(new ActivityAddVO(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "修改活动草稿或被驳回的活动")
    public Result<Void> update(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long id,
                                    @Valid @RequestBody ActivityAddDTO request) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        activityService.update(id, StpUtil.getLoginIdAsLong(), request);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "取消尚未开始的待审或已通过活动，并取消其有效报名")
    public Result<Void> cancel(@PathVariable @jakarta.validation.constraints.Positive long id, @Valid @RequestBody ActivityCancelDTO request) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        activityService.cancel(id, StpUtil.getLoginIdAsLong(), request.reason());
        return Result.success();
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "撤回本人负责活动的待审核申请，恢复草稿")
    public Result<Void> withdraw(@PathVariable @jakarta.validation.constraints.Positive long id) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        activityService.withdraw(id, StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "提交活动审核")
    public Result<Void> submit(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long id) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        activityService.submit(id, StpUtil.getLoginIdAsLong());
        return Result.success();
    }
}
