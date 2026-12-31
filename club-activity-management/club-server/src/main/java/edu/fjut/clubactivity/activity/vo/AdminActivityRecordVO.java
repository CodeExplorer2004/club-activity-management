package edu.fjut.clubactivity.activity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 按当前处理状态查询的活动摘要，并非不可变历史台账。 */
public record AdminActivityRecordVO(
        @Schema(description = "活动ID") long id,
        @Schema(description = "活动标题") String title,
        @Schema(description = "当前社团名称，包含停用社团") String clubName,
        @Schema(description = "活动当前处理状态") String auditStatus,
        @Schema(description = "最近审核时间；取消活动取取消时间，缺失为null") LocalDateTime lastProcessedAt) {
}
