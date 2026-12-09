package edu.fjut.clubactivity.activity.controller;

import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.ActivityVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "活动浏览", description = "公开浏览审核通过的活动")
@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    @Operation(summary = "获取已发布活动列表")
    public Result<PageResult<ActivityVO>> list(@Valid PageQuery page, @RequestParam(defaultValue = "ALL") String phase) {
        return Result.success(activityService.listPublished(page, phase));
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取已发布活动详情")
    public Result<ActivityVO> detail(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long id) {
        return Result.success(activityService.detailPublished(id));
    }
}
