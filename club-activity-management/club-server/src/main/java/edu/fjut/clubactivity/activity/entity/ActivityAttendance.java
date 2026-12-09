package edu.fjut.clubactivity.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 负责人对一条有效报名执行的签到记录。 */
@Data
@TableName("activity_attendance")
public class ActivityAttendance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long registrationId;
    private Long checkedInBy;
    private LocalDateTime checkedInAt;
}
