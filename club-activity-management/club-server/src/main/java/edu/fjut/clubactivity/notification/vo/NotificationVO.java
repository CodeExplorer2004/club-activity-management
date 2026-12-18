package edu.fjut.clubactivity.notification.vo;
import java.time.LocalDateTime;
public record NotificationVO(long id, String type, String title, String content, boolean isRead, LocalDateTime createdAt) {}
