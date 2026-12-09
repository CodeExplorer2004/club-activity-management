package edu.fjut.clubactivity.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 已签到学生在活动结束后提交的评价。 */
@Data
@TableName("activity_review")
public class ActivityReview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private Long userId;
    private Integer score;
    private String reviewContent;
    private LocalDateTime createdAt;
}
