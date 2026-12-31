package edu.fjut.clubactivity.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import edu.fjut.clubactivity.activity.enums.AttachmentCategory;
import java.time.LocalDateTime;
import lombok.Data;

/** 活动资料元数据。存储键只用于服务端定位，原始名称仅用于展示和下载。 */
@Data
@TableName("activity_attachment")
public class ActivityAttachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private AttachmentCategory category;
    private String originalName;
    private String storageKey;
    private Long sizeBytes;
    private Long uploaderId;
    private LocalDateTime uploadedAt;
}
