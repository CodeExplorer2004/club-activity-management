package edu.fjut.clubactivity.club.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 社团基本信息。负责人ID也是后端数据范围校验的依据。 */
@Data
@TableName("club_info")
public class Club {
    /** 社团主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 社团名称，数据库唯一约束防止重名。 */
    private String clubName;
    /** 社团简介，供公开浏览及成员查看。 */
    private String description;
    /** 社团 Logo 的同源相对 URL；为空时显示默认首字图。 */
    private String logoUrl;
    /** 现任负责人用户 ID，交接后既有活动也由新负责人管理。 */
    private Long leaderUserId;
    /** 社团状态：ACTIVE 启用、DISABLED 停用；停用保留关联业务记录。 */
    private String status;
    /** 社团建立时间。 */
    private LocalDateTime createdAt;
}
