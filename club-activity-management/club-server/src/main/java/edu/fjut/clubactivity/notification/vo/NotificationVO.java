package edu.fjut.clubactivity.notification.vo;
import java.time.LocalDateTime;
/**
 * 本人消息的只读响应，不暴露接收人 ID。
 * @param id 消息 ID，用于标记单条已读
 * @param type 入社审批、活动审核或活动取消的结果编码
 * @param title 业务消息标题
 * @param content 事件发生时生成的正文与理由
 * @param isRead 当前消息是否已读
 * @param createdAt 消息创建时间
 */
public record NotificationVO(long id, String type, String title, String content, boolean isRead, LocalDateTime createdAt) {}
