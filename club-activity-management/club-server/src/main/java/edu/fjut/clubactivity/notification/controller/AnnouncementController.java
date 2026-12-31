package edu.fjut.clubactivity.notification.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.notification.dto.AnnouncementAddDTO;
import edu.fjut.clubactivity.notification.service.AnnouncementService;
import edu.fjut.clubactivity.notification.vo.AnnouncementVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 登录用户阅读公告，服务层根据账号的管理角色和社团归属校验发布及撤下权限。 */
@Validated
@RestController
@RequestMapping("/api/announcements")
@Tag(name = "通知公告")
@SecurityRequirement(name = "satoken")
public class AnnouncementController {
    private final AnnouncementService announcements;

    public AnnouncementController(AnnouncementService announcements) {
        this.announcements = announcements;
    }

    @GetMapping
    @Operation(summary = "分页查看当前可见公告")
    public Result<PageResult<AnnouncementVO>> list(@Valid PageQuery page) {
        return Result.success(announcements.list(StpUtil.getLoginIdAsLong(), page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "阅读当前可见公告")
    public Result<AnnouncementVO> detail(@PathVariable @Positive long id) {
        return Result.success(announcements.detail(StpUtil.getLoginIdAsLong(), id));
    }

    @GetMapping("/manage")
    @Operation(summary = "分页查看可管理的公告，含撤下记录")
    public Result<PageResult<AnnouncementVO>> manage(@Valid PageQuery page) {
        return Result.success(announcements.manage(StpUtil.getLoginIdAsLong(), page));
    }

    @PostMapping
    @Operation(summary = "发布全校或指定社团公告")
    public Result<Void> publish(@RequestBody @Valid AnnouncementAddDTO request) {
        announcements.publish(StpUtil.getLoginIdAsLong(), request);
        return Result.success();
    }

    @PatchMapping("/{id}/withdraw")
    @Operation(summary = "撤下公告并保留管理记录")
    public Result<Void> withdraw(@PathVariable @Positive long id) {
        announcements.withdraw(StpUtil.getLoginIdAsLong(), id);
        return Result.success();
    }
}
