package edu.fjut.clubactivity.club.controller;
import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.club.service.ClubMembershipService;
import edu.fjut.clubactivity.club.vo.MyClubVO;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 学生本人已加入社团的查询与退出接口。 */
@Tag(name = "学生-我的社团")
@SecurityRequirement(name = "satoken")
@RestController
@Validated
@RequestMapping("/api/me/clubs")
public class MyClubController {
    private final ClubMembershipService memberships;
    public MyClubController(ClubMembershipService memberships) { this.memberships = memberships; }

    /** 普通成员退出本人加入的社团，负责人不可通过该接口退出。 */
    @DeleteMapping("/{clubId}/membership")
    @Operation(summary = "普通成员退出本人加入的社团")
    public Result<Void> leave(@PathVariable @Positive long clubId) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        memberships.leave(clubId, StpUtil.getLoginIdAsLong());
        return Result.success();
    }

    /** 分页查询本人已加入且仍处于启用状态的社团。 */
    @GetMapping
    @Operation(summary = "分页查询本人加入的启用社团")
    public Result<PageResult<MyClubVO>> list(@Valid @ModelAttribute PageQuery query) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(memberships.listForUser(StpUtil.getLoginIdAsLong(), query));
    }
}
