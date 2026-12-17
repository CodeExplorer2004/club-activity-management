package edu.fjut.clubactivity.club.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.dto.ClubJoinApplyDTO;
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
import edu.fjut.clubactivity.club.vo.JoinApplicationAddVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 学生入社申请接口，仅可操作当前登录学生本人的申请。 */
@Tag(name = "学生-入社申请", description = "需要 STUDENT 角色")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
public class JoinApplicationController {

    private final JoinApplicationService applicationService;

    public JoinApplicationController(JoinApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /** 向指定已启用社团提交入社申请，重复待审申请由服务层拦截。 */
    @PostMapping("/api/clubs/{clubId}/join-applications")
    @Operation(summary = "提交入社申请")
    public Result<JoinApplicationAddVO> apply(@Parameter(description = "社团 ID", example = "1") @PathVariable @Positive long clubId,
                                                 @Valid @RequestBody ClubJoinApplyDTO request) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        long id = applicationService.apply(clubId, StpUtil.getLoginIdAsLong(), request.reason());
        return Result.success(new JoinApplicationAddVO(id));
    }

    /** 分页查询当前学生本人提交过的全部入社申请。 */
    @GetMapping("/api/me/join-applications")
    @Operation(summary = "获取我的入社申请")
    public Result<PageResult<JoinApplicationVO>> myApplications(@Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(applicationService.listForUser(StpUtil.getLoginIdAsLong(), page));
    }

    /** 只允许当前学生撤回自己的待审申请，不删除历史记录。 */
    @PatchMapping("/api/me/join-applications/{applicationId}/withdraw")
    @Operation(summary = "撤回本人待审核入社申请")
    public Result<Void> withdraw(@PathVariable @Positive long applicationId) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        applicationService.withdraw(applicationId, StpUtil.getLoginIdAsLong());
        return Result.success();
    }
}
