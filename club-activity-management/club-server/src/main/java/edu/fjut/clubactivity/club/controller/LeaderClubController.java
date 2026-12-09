package edu.fjut.clubactivity.club.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "负责人-社团查询")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/leader/clubs")
public class LeaderClubController {
    private final ClubService clubService;
    public LeaderClubController(ClubService clubService) { this.clubService = clubService; }

    @GetMapping
    @Operation(summary = "分页查询本人负责的已启用社团")
    public Result<PageResult<ClubVO>> list(@Valid @ModelAttribute PageQuery page,
            @RequestParam(defaultValue = "") String keyword) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(clubService.listForLeader(StpUtil.getLoginIdAsLong(), page, keyword));
    }
}
