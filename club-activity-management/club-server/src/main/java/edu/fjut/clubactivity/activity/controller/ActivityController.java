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

/** 活动公开浏览接口，仅返回已发布的活动，不要求登录。 */
@Tag(name = "活动浏览", description = "公开浏览审核通过的活动")
@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 分页查询已发布活动，关键词匹配活动标题或主办社团，可同时按阶段筛选。 */
    @GetMapping
    @Operation(summary = "获取已发布活动列表")
    public Result<PageResult<ActivityVO>> list(@Valid PageQuery page, @RequestParam(defaultValue = "ALL") String phase,
                                              @RequestParam(defaultValue = "") String keyword) {
        return Result.success(activityService.listPublished(page, phase, keyword));
    }

    /** 查询单个已发布活动详情，未发布的活动按不存在处理。 */
    @GetMapping("/{id}")
    @Operation(summary = "获取已发布活动详情")
    public Result<ActivityVO> detail(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long id) {
        return Result.success(activityService.detailPublished(id));
    }
}
