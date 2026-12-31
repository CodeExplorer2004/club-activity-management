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
    /** 活动主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 主办社团 ID；活动创建后不能转移到其他社团。 */
    private Long clubId;
    /** 活动标题，供列表展示和关键词搜索。 */
    private String title;
    /** 活动简介与安排；流程和安全说明由负责人填写在此处。 */
    private String description;
    /** 活动举办地点。 */
    private String location;
    /** 人数上限；已报名和已签到记录共同占用名额。 */
    private Integer capacity;
    /** 报名开放时间，包含该时刻。 */
    private LocalDateTime signupStartAt;
    /** 报名截止时间，包含该时刻；本人取消报名也受此时间限制。 */
    private LocalDateTime signupEndAt;
    /** 活动开始时间；从该时刻起允许签到，不再允许取消活动。 */
    private LocalDateTime startAt;
    /** 活动结束时间；签到包含该时刻，评价须严格晚于该时刻。 */
    private LocalDateTime endAt;
    /** 审核状态：DRAFT、PENDING、APPROVED、REJECTED、CANCELLED；与时间阶段分开保存和计算。 */
    private String auditStatus;
    /** 当前驳回理由；重新提交审核时清空，既有审核记录仍保留。 */
    private String rejectReason;
    /** 活动取消原因，随取消记录保留并展示给原有效报名者。 */
    private String cancelReason;
    /** 活动取消时间；与报名记录中的本人取消时间含义不同。 */
    private LocalDateTime cancelledAt;
    /** 创建活动时的用户 ID，不随社团负责人交接而改写。 */
    private Long createdBy;
    /** 活动创建时间。 */
    private LocalDateTime createdAt;
    /** 活动主表记录最近更新时间，不替代独立的审核历史。 */
    private LocalDateTime updatedAt;
}
