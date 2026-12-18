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
    @TableId(type = IdType.AUTO)
    private Long id;
    private String clubName;
    private String description;
    private String logoUrl;
    private Long leaderUserId;
    private String status;
    private LocalDateTime createdAt;
}
