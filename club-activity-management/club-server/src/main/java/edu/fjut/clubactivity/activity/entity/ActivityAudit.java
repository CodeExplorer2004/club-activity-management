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
    /** 审核记录主键。 */
    private Long id;
    /** 被审核活动ID，重提不会删除已有记录。 */
    private Long activityId;
    /** 实际审核人ID，姓名查询时关联当前资料。 */
    private Long auditorId;
    /** 审核结论，仅APPROVE或REJECT。 */
    private String decision;
    /** 审核理由，通过时可为空。 */
    private String reason;
    /** 实际审核时间，由数据库写入。 */
    private LocalDateTime auditedAt;
}
