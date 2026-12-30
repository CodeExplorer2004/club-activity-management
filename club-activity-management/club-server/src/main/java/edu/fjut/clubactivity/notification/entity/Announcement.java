package edu.fjut.clubactivity.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 按发布范围保存一份公告，阅读时再匹配成员关系。 */
@Data
@TableName("announcement")
public class Announcement {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 社团编号为空时面向所有登录用户。 */
    private Long clubId;
    private String title;
    private String content;
    private Long publisherId;
    /** 固定发布时的角色，避免负责人交接后混淆团委公告和社团自主公告。 */
    private String publisherRole;
    private LocalDateTime publishedAt;
    private Long withdrawnBy;
    /** 未撤下时为空。 */
    private LocalDateTime withdrawnAt;
}
