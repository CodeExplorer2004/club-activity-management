package edu.fjut.clubactivity.club.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.club.vo.JoinApplicationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 负责人入社审批接口，仅可查看和审批本人负责社团的申请。 */
@Tag(name = "负责人-入社审批", description = "需要 LEADER 角色，仅处理本人负责社团的申请")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
@RequestMapping("/api/leader/join-applications")
public class LeaderJoinApplicationController {

    private final JoinApplicationService applicationService;

    public LeaderJoinApplicationController(JoinApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /** 默认只显示待办，查看历史需显式选择状态或 ALL。 */
    @GetMapping
    @Operation(summary = "获取所负责社团的入社申请")
    public Result<PageResult<JoinApplicationVO>> list(@Valid @ModelAttribute PageQuery page,
                                                     @RequestParam(defaultValue = "PENDING") String status) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(applicationService.listForLeader(StpUtil.getLoginIdAsLong(), page, status));
    }

    /** 对待审批入社申请给出通过或驳回结论，通过后学生成为社团成员。 */
    @PatchMapping("/{id}")
    @Operation(summary = "审批入社申请")
    public Result<Void> decide(@Parameter(description = "入社申请 ID", example = "1") @PathVariable @Positive long id,
                                    @Valid @RequestBody JoinApplicationAuditDTO request) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        applicationService.decide(id, StpUtil.getLoginIdAsLong(), request);
        return Result.success();
    }
}
