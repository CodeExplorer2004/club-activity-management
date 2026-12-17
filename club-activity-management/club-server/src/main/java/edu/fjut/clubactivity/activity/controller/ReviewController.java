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

/** 活动评价接口，按角色分别开放学生提交查询与负责人、管理员聚合查看。 */
@Tag(name = "活动评价", description = "学生提交与本人查询、负责人和管理员按活动查看反馈")
@SecurityRequirement(name = "satoken")
@RestController
public class ReviewController {

    private final ActivityReviewService reviewService;

    public ReviewController(ActivityReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /** 负责人查看本人负责活动的评价分页与平均分，归属由服务层校验。 */
    @GetMapping("/api/leader/activities/{activityId}/reviews")
    @Operation(summary = "查询本人负责社团活动的反馈及平均分")
    public Result<ActivityFeedbackVO> leaderFeedback(@PathVariable @jakarta.validation.constraints.Positive long activityId,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        return Result.success(reviewService.feedbackForLeader(activityId, StpUtil.getLoginIdAsLong(), page));
    }

    /** 管理员查看任意活动的评价分页与平均分。 */
    @GetMapping("/api/admin/activities/{activityId}/reviews")
    @Operation(summary = "管理员查询指定活动的反馈及平均分")
    public Result<ActivityFeedbackVO> adminFeedback(@PathVariable @jakarta.validation.constraints.Positive long activityId,
            @Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.ADMIN.code());
        return Result.success(reviewService.feedbackForAdmin(activityId, page));
    }

    /** 分页查询当前学生本人已提交的活动评价。 */
    @GetMapping("/api/me/reviews")
    @Operation(summary = "分页查询本人已提交的评价")
    public Result<PageResult<ActivityReviewVO>> mine(@Valid @ModelAttribute PageQuery page) {
        StpUtil.checkRole(RoleCode.STUDENT.code());
        return Result.success(reviewService.listForUser(StpUtil.getLoginIdAsLong(), page));
    }

    /** 学生为已结束且已参加的活动提交一次评分与评价，重复提交由服务层拦截。 */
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
