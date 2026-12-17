package edu.fjut.clubactivity.activity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 活动展示对象；phase 为按当前业务时间计算的实时阶段，canCancel 仅表示业务上允许取消。 */
@Schema(description = "活动信息")
public record ActivityVO(
        @Schema(description = "记录 ID")
        long id,
        @Schema(description = "社团 ID")
        long clubId,
        @Schema(description = "社团名称")
        String clubName,
        @Schema(description = "活动标题")
        String title,
        @Schema(description = "活动简介")
        String description,
        @Schema(description = "活动地点")
        String location,
        @Schema(description = "活动人数上限")
        int capacity,
        @Schema(description = "报名开始时间（Asia/Shanghai）", example = "2026-12-10T14:00:00")
        LocalDateTime signupStartAt,
        @Schema(description = "报名截止时间（Asia/Shanghai）", example = "2026-12-10T14:00:00")
        LocalDateTime signupEndAt,
        @Schema(description = "活动开始时间（Asia/Shanghai）", example = "2026-12-10T14:00:00")
        LocalDateTime startAt,
        @Schema(description = "活动结束时间（Asia/Shanghai）", example = "2026-12-10T14:00:00")
        LocalDateTime endAt,
        @Schema(description = "审核状态：DRAFT 草稿，PENDING 待审核，APPROVED 通过，REJECTED 驳回")
        String auditStatus,
        @Schema(description = "活动阶段：未通过审核时为 DRAFT/PENDING/REJECTED；通过审核后为 NOT_OPEN 未开放报名，REGISTRATION_OPEN 报名中，WAITING_START 待开始，IN_PROGRESS 进行中，FINISHED 已结束")
        String phase,
        @Schema(description = "审核驳回理由")
        String rejectReason,
        @Schema(description = "活动取消原因") String cancelReason,
        @Schema(description = "活动取消时间") LocalDateTime cancelledAt,
        @Schema(description = "业务时间和状态允许取消，实际操作仍须负责人角色及归属") boolean canCancel) {
}
