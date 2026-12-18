package edu.fjut.clubactivity.club.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.ClubUpdateDTO;
import edu.fjut.clubactivity.club.dto.LeaderTransferDTO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.vo.AdminClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import edu.fjut.clubactivity.club.vo.ClubAddVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import edu.fjut.clubactivity.club.dto.ClubStatusUpdateDTO;


/** 管理员社团管理接口，负责社团创建、修改与负责人交接。 */
@Tag(name = "管理员-社团管理", description = "需要 ADMIN 角色")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
@RequestMapping("/api/admin/clubs")
public class AdminClubController {

    private final ClubService clubService;

    public AdminClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    /** 启用或停用社团，保留所有历史数据。 */
    @PatchMapping("/{clubId}/status")
    @Operation(summary = "启用或停用社团")
    public Result<Void> changeStatus(@PathVariable @Positive long clubId,
            @Valid @RequestBody ClubStatusUpdateDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        clubService.changeStatus(clubId, request.status());
        return Result.success();
    }

    /** 分页查询全部社团，含负责人身份信息，仅供管理端使用。 */
    @GetMapping
    @Operation(summary = "获取管理端社团列表")
    public Result<PageResult<AdminClubVO>> list(@Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(clubService.listForAdmin(page));
    }

    /** 将社团负责人交接给指定用户，原负责人同步退出该社团。 */
    @PatchMapping("/{clubId}/leader")
    @Operation(summary = "交接负责人并使原负责人退出该社团")
    public Result<Void> transferLeader(@PathVariable @Positive long clubId, @Valid @RequestBody LeaderTransferDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        clubService.transferLeader(clubId, request.leaderUserId(), StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    /** 修改社团的名称与简介。 */
    @PutMapping("/{clubId}")
    @Operation(summary = "修改社团名称与简介")
    public Result<Void> update(@PathVariable @Positive long clubId, @Valid @RequestBody ClubUpdateDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        clubService.update(clubId, request);
        return Result.success();
    }

    /** 创建社团并指定一名启用中的学生作为负责人。 */
    @PostMapping
    @Operation(summary = "创建社团并指定负责人")
    public Result<ClubAddVO> create(@Valid @RequestBody ClubAddDTO request) {
        // 前端隐藏按钮不等于安全，管理员接口必须在后端再次校验角色。
        StpUtil.checkRole(RoleCode.ADMIN.code());
        long clubId = clubService.create(request, StpUtil.getLoginIdAsLong());
        return Result.success(new ClubAddVO(clubId));
    }
}
