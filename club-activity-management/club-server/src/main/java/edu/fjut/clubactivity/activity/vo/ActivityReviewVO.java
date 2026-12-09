package edu.fjut.clubactivity.activity.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
@Schema(description = "活动评分与评价内容，不含学生身份信息")
public record ActivityReviewVO(long id, long activityId, String activityTitle, int score, String content, LocalDateTime createdAt) {}
