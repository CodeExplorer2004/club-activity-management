package edu.fjut.clubactivity.notification.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;
/** 本人业务通知，接收人字段不直接返回前端。 */
@Data
@TableName("notification")
public class Notification {
    /** 消息主键，由数据库自增生成。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 接收人用户 ID；列表、统计与已读操作均据此隔离本人数据。 */
    private Long userId;
    /** 业务结果编码：JOIN_APPROVED、JOIN_REJECTED、ACTIVITY_APPROVED、ACTIVITY_REJECTED、ACTIVITY_CANCELLED。 */
    private String type;
    /** 消息标题，由对应业务事件的固定模板生成。 */
    private String title;
    /** 消息正文，保留事件发生时的名称、处理结果和理由。 */
    private String content;
    /** 是否已读；新消息默认为 false，预览消息不自动修改此字段。 */
    private Boolean isRead;
    /** 消息创建时间，默认由数据库生成。 */
    private LocalDateTime createdAt;
}
