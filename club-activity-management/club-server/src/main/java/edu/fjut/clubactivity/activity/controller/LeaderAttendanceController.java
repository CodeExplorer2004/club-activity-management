package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.service.ActivityRegistrationService;
import edu.fjut.clubactivity.activity.service.AttendanceService;
import edu.fjut.clubactivity.activity.vo.ActivityRegistrationVO;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

/** 负责人报名名单与签到接口，仅可操作本人负责社团的活动。 */
@Tag(name = "负责人-报名与签到", description = "需要 LEADER 角色，仅管理本人负责社团的活动")
@SecurityRequirement(name = "satoken")
@RestController
public class LeaderAttendanceController {

    private final ActivityRegistrationService registrationService;
    private final AttendanceService attendanceService;

    public LeaderAttendanceController(ActivityRegistrationService registrationService,
                                      AttendanceService attendanceService) {
        this.registrationService = registrationService;
        this.attendanceService = attendanceService;
    }

    /** 按学号或姓名查询指定活动的报名名单，关键词不能放宽活动归属检查。 */
    @GetMapping("/api/leader/activities/{activityId}/registrations")
    @Operation(summary = "获取活动报名名单")
    public Result<PageResult<ActivityRegistrationVO>> registrations(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long activityId,
                                                                   @Valid PageQuery page, @RequestParam(defaultValue = "") String keyword) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(registrationService.listForActivity(
                activityId, StpUtil.getLoginIdAsLong(), page, keyword));
    }

    /** 为指定报名记录签到，仅活动进行期间且活动归属本人时允许。 */
    @PatchMapping("/api/leader/registrations/{registrationId}/check-in")
    @Operation(summary = "为报名学生签到")
    public Result<Void> checkIn(@Parameter(description = "报名记录 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long registrationId) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        attendanceService.checkIn(registrationId, StpUtil.getLoginIdAsLong());
        return Result.success();
    }
}
