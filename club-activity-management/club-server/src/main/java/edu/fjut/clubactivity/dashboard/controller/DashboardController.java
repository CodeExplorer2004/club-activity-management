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

@Tag(name = "管理员-数据统计", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @Operation(summary = "获取管理端统计概览")
    public Result<DashboardVO> summary() {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(dashboardService.adminSummary());
    }
}
