package edu.fjut.clubactivity.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 活动主表，只保存审核状态；报名中、进行中等阶段由时间实时计算。 */
@Data
@TableName("activity_info")
public class Activity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long clubId;
    private String title;
    private String description;
    private String location;
    private Integer capacity;
    private LocalDateTime signupStartAt;
    private LocalDateTime signupEndAt;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String auditStatus;
    private String rejectReason;
    private String cancelReason;
    private LocalDateTime cancelledAt;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
