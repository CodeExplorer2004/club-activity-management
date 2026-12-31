package edu.fjut.clubactivity.activity.vo;

import edu.fjut.clubactivity.activity.enums.AttachmentCategory;
import java.time.LocalDateTime;

/** 负责人和管理员共用的资料清单，不暴露磁盘路径。 */
public record ActivityAttachmentVO(long id, AttachmentCategory category, String originalName, long sizeBytes,
                                   String uploaderName, LocalDateTime uploadedAt) {
}
