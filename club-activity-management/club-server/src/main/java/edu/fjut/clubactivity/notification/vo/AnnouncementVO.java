package edu.fjut.clubactivity.notification.vo;

import java.time.LocalDateTime;

/** 公告阅读及管理记录。社团为空表示全校，撤下时间仅在管理列表中可能有值。 */
public record AnnouncementVO(long id, String title, String content, Long clubId, String clubName,
                             String publisherName, String publisherRole, LocalDateTime publishedAt,
                             LocalDateTime withdrawnAt) {}
