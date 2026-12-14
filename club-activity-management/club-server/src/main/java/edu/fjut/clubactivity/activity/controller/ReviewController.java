package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.dto.ActivityReviewAddDTO;
import edu.fjut.clubactivity.activity.service.ActivityReviewService;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.activity.vo.ActivityReviewVO;
import edu.fjut.clubactivity.activity.vo.ActivityFeedbackVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "活动评价", description = "学生提交与本人查询、负责人和管理员按活动查看反馈")
@SecurityRequirement(name = "satoken")
@RestController
public class ReviewController {

    private final ActivityReviewService reviewService;

    public ReviewController(ActivityReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/leader/activities/{activityId}/reviews")
    @Operation(summary = "查询本人负责社团活动的反馈及平均分")
    public Result<ActivityFeedbackVO> leaderFeedback(@PathVariable @jakarta.validation.constraints.Positive long activityId,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(reviewService.feedbackForLeader(activityId, StpUtil.getLoginIdAsLong(), page));
    }

    @GetMapping("/api/admin/activities/{activityId}/reviews")
    @Operation(summary = "管理员查询指定活动的反馈及平均分")
    public Result<ActivityFeedbackVO> adminFeedback(@PathVariable @jakarta.validation.constraints.Positive long activityId,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(reviewService.feedbackForAdmin(activityId, page));
    }

    @GetMapping("/api/me/reviews")
    @Operation(summary = "分页查询本人已提交的评价")
    public Result<PageResult<ActivityReviewVO>> mine(@Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(reviewService.listForUser(StpUtil.getLoginIdAsLong(), page));
    }

    @PostMapping("/api/activities/{activityId}/reviews")
    @Operation(summary = "提交活动评分与评价")
    public Result<Map<String, Long>> review(@Parameter(description = "活动 ID", example = "1") @PathVariable @jakarta.validation.constraints.Positive long activityId,
                                                  @Valid @RequestBody ActivityReviewAddDTO request) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        long id = reviewService.review(
                activityId, StpUtil.getLoginIdAsLong(), request.score(), request.content());
        return Result.success(Map.of("reviewId", id));
    }
}
