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

    @GetMapping
    @Operation(summary = "获取管理端社团列表")
    public Result<PageResult<AdminClubVO>> list(@Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(clubService.listForAdmin(page));
    }

    @PatchMapping("/{clubId}/leader")
    @Operation(summary = "交接负责人并使原负责人退出该社团")
    public Result<Void> transferLeader(@PathVariable @Positive long clubId, @Valid @RequestBody LeaderTransferDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        clubService.transferLeader(clubId, request.leaderUserId(), StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    @PutMapping("/{clubId}")
    @Operation(summary = "修改社团名称与简介")
    public Result<Void> update(@PathVariable @Positive long clubId, @Valid @RequestBody ClubUpdateDTO request) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        clubService.update(clubId, request);
        return Result.success();
    }

    @PostMapping
    @Operation(summary = "创建社团并指定负责人")
    public Result<ClubAddVO> create(@Valid @RequestBody ClubAddDTO request) {
        // 前端隐藏按钮不等于安全，管理员接口必须在后端再次校验角色。
        StpUtil.checkRole(RoleCode.ADMIN.code());
        long clubId = clubService.create(request, StpUtil.getLoginIdAsLong());
        return Result.success(new ClubAddVO(clubId));
    }
}
