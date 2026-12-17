package edu.fjut.clubactivity.activity.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
/** 活动评价反馈分页；averageScore 按该活动全部评价计算，不受当前分页筛选影响。 */
@Schema(description = "按活动聚合的评价分页，平均分覆盖该活动全部评价，无评价时为空")
public record ActivityFeedbackVO(List<ActivityReviewVO> records, long total, long page, long size, BigDecimal averageScore) {}
