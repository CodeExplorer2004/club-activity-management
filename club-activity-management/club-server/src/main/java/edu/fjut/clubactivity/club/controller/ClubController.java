package edu.fjut.clubactivity.club.controller;

import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 不登录也可以浏览已启用社团。 */
@Tag(name = "社团浏览", description = "公开浏览已启用社团")
@Validated
@RestController
@RequestMapping("/api/clubs")
public class ClubController {

    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    @Operation(summary = "获取社团列表")
    public Result<PageResult<ClubVO>> list(@Valid @ModelAttribute PageQuery page) {
        return Result.success(clubService.listPublished(page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取社团详情")
    public Result<ClubVO> detail(@Parameter(description = "社团 ID", example = "1") @PathVariable @Positive long id) {
        return Result.success(clubService.detail(id));
    }
}
