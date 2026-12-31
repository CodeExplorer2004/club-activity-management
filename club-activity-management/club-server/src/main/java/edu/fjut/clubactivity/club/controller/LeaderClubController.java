package edu.fjut.clubactivity.club.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.service.ClubMembershipService;
import edu.fjut.clubactivity.club.vo.ClubMemberVO;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PostMapping;
import java.util.Map;


/** 负责人社团查询与成员管理接口，服务层校验社团归属当前负责人。 */
@Tag(name = "负责人-社团查询")
@SecurityRequirement(name = "satoken")
@Validated
@RestController
@RequestMapping("/api/leader/clubs")
public class LeaderClubController {
    private final ClubService clubService;
    private final ClubMembershipService memberships;
    public LeaderClubController(ClubService clubService, ClubMembershipService memberships) {
        this.clubService = clubService;
        this.memberships = memberships;
    }

    /** 现任负责人上传或更换启用社团 Logo，文件校验和归属限制交由服务层处理。 */
    @PostMapping("/{clubId}/logo")
    @Operation(summary = "上传或更换本社团Logo")
    public Result<Map<String, String>> uploadLogo(@PathVariable @Positive long clubId,
            @RequestParam("file") MultipartFile file) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        String url = clubService.updateLogo(clubId, StpUtil.getLoginIdAsLong(), file);
        return Result.success(Map.of("logoUrl", url));
    }
    /** 移除本人负责且启用社团的 Logo；管理员角色本身不获得修改权限。 */
    @DeleteMapping("/{clubId}/logo")
    @Operation(summary = "移除本社团Logo")
    public Result<Void> removeLogo(@PathVariable @Positive long clubId) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        clubService.updateLogo(clubId, StpUtil.getLoginIdAsLong(), null);
        return Result.success();
    }

    /** 移除本人负责社团中的普通成员，不能移除负责人本人。 */
    @DeleteMapping("/{clubId}/members/{userId}")
    @Operation(summary = "移除本人负责社团的普通成员")
    public Result<Void> remove(@PathVariable @Positive long clubId, @PathVariable @Positive long userId) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        memberships.remove(clubId, StpUtil.getLoginIdAsLong(), userId);
        return Result.success();
    }

    /** 分页查询指定社团的有效成员，含学生学号与姓名。 */
    @GetMapping("/{clubId}/members")
    @Operation(summary = "分页查看本人负责社团的有效成员")
    public Result<PageResult<ClubMemberVO>> members(@PathVariable @Positive long clubId,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(memberships.listForLeader(clubId, StpUtil.getLoginIdAsLong(), page));
    }

    /** 分页查询本人负责的已启用社团，可按名称关键字模糊筛选。 */
    @GetMapping
    @Operation(summary = "分页查询本人负责的已启用社团")
    public Result<PageResult<ClubVO>> list(@Valid @ModelAttribute PageQuery page,
            @RequestParam(defaultValue = "") String keyword) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(clubService.listForLeader(StpUtil.getLoginIdAsLong(), page, keyword));
    }
}
