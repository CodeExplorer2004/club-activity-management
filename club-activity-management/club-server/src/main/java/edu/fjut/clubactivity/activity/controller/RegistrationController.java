package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.service.ActivityRegistrationService;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.MyActivityVO;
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
import edu.fjut.clubactivity.activity.vo.ActivityRegistrationAddVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** 学生活动报名接口，所有操作限定为当前登录学生本人。 */
@Tag(name = "学生-活动报名", description = "需要 STUDENT 角色")
@SecurityRequirement(name = "satoken")
@RestController
public class RegistrationController {

    private final ActivityRegistrationService registrationService;
    private final ActivityService activityService;

    public RegistrationController(ActivityRegistrationService registrationService, ActivityService activityService) {
        this.registrationService = registrationService;
        this.activityService = activityService;
    }

    /** 报名参加已发布且处于报名期的活动，返回报名记录 ID。 */
    @PostMapping("/api/activities/{activityId}/registrations")
    @Operation(summary = "报名参加活动")
    public Result<ActivityRegistrationAddVO> register(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long activityId) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        long id = registrationService.register(activityId, StpUtil.getLoginIdAsLong());
        return Result.success(new ActivityRegistrationAddVO(id));
    }

    /** 取消本人的报名记录，仅允许活动开始前操作。 */
    @PatchMapping("/api/registrations/{registrationId}/cancel")
    @Operation(summary = "取消活动报名")
    public Result<Void> cancel(@Parameter(description = "报名记录 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long registrationId) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        registrationService.cancel(registrationId, StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    /** 分页查询当前学生自己的全部报名记录。 */
    @GetMapping("/api/me/registrations")
    @Operation(summary = "获取我的活动报名")
    public Result<PageResult<ActivityRegistrationVO>> mine(@Valid PageQuery page) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(registrationService.listForUser(StpUtil.getLoginIdAsLong(), page));
    }

    /** 当前学生查看自己参加过的活动，用户身份只从会话获取。 */
    @GetMapping("/api/me/activities/{activityId}")
    @Operation(summary = "查看我的活动完整详情")
    public Result<MyActivityVO> detail(@PathVariable @jakarta.validation.constraints.Positive long activityId) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(activityService.detailForUser(activityId, StpUtil.getLoginIdAsLong()));
    }
}
