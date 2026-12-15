package edu.fjut.clubactivity.dashboard.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.dashboard.service.DashboardService;
import edu.fjut.clubactivity.dashboard.vo.DashboardVO;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员数据统计接口，仅返回汇总数字与排行榜。 */
@Tag(name = "管理员-数据统计", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** 获取管理端统计概览：各状态计数与社团活动数排行。 */
    @GetMapping
    @Operation(summary = "获取管理端统计概览")
    public Result<DashboardVO> summary() {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(dashboardService.adminSummary());
    }
}
