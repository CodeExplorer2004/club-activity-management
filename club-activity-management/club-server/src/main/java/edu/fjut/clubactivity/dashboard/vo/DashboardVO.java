package edu.fjut.clubactivity.dashboard.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** 管理员总览统计；活动数只统计已通过审核的活动，报名数只统计有效报名与已签到。 */
@Schema(description = "管理端统计概览")
public record DashboardVO(
        @Schema(description = "用户总数")
        long userCount,
        @Schema(description = "社团总数")
        long clubCount,
        @Schema(description = "活动总数")
        long activityCount,
        @Schema(description = "报名记录总数")
        long registrationCount,
        @Schema(description = "签到记录总数")
        long attendanceCount,
        @Schema(description = "评价总数")
        long reviewCount,
        @Schema(description = "各社团活动数量")
        List<ClubActivityCount> clubActivityCounts) {

    @Schema(description = "社团活动数量")
    public record ClubActivityCount(
            @Schema(description = "社团 ID")
            long clubId,
            @Schema(description = "社团名称")
            String clubName,
            @Schema(description = "该社团活动数量")
            long activityCount) {
    }
}
