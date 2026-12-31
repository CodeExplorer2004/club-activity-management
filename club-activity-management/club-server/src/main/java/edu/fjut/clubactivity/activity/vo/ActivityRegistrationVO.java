package edu.fjut.clubactivity.activity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 活动报名记录展示对象，包含学生信息、报名截止时间和评价资格。 */
@Schema(description = "活动报名信息")
public record ActivityRegistrationVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "活动 ID")
        long activityId,
        @Schema(description = "活动标题")
        String activityTitle,
        @Schema(description = "用户 ID")
        long userId,
        @Schema(description = "学号", example = "2026010001")
        String studentNo,
        @Schema(description = "姓名")
        String realName,
        @Schema(description = "报名状态：REGISTERED 已报名，CANCELLED 已取消，CHECKED_IN 已签到")
        String status,
        @Schema(description = "报名时间", example = "2026-12-10T14:00:00")
        LocalDateTime registeredAt,
        @Schema(description = "报名截止时刻的 Unix 毫秒时间戳")
        long signupEndAtMillis,
        @Schema(description = "活动结束时间", example = "2026-12-10T14:00:00")
        LocalDateTime activityEndAt,
        @Schema(description = "当前是否可以评价")
        boolean canReview,
        @Schema(description = "活动审核或取消状态") String activityAuditStatus,
        @Schema(description = "活动取消原因") String activityCancelReason,
        @Schema(description = "活动取消时间") LocalDateTime activityCancelledAt) {
}
