package edu.fjut.clubactivity.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 每次管理员审批都保存一条独立记录，避免只保留最终状态。 */
@Data
@TableName("activity_audit")
public class ActivityAudit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private Long auditorId;
    private String decision;
    private String reason;
    private LocalDateTime auditedAt;
}
