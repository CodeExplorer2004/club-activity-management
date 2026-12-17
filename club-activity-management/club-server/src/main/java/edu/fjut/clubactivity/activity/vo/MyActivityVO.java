package edu.fjut.clubactivity.activity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 本人活动详情：完整活动信息与当前报名状态，取消后的历史仍可查看。 */
@Schema(description = "我的活动详情")
public record MyActivityVO(
        @Schema(description = "活动完整信息") ActivityVO activity,
        @Schema(description = "本人报名状态：REGISTERED/CHECKED_IN/CANCELLED") String registrationStatus,
        @Schema(description = "本人报名时间") LocalDateTime registeredAt,
        @Schema(description = "本人报名取消时间") LocalDateTime cancelledAt) {
}
