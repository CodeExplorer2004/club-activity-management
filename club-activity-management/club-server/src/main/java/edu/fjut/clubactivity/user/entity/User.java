package edu.fjut.clubactivity.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.ToString;

/** 系统用户。密码字段只保存 BCrypt 哈希。 */
@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String realName;
    @ToString.Exclude
    private String passwordHash;
    private Boolean enabled;
    private String avatarUrl;
    private LocalDateTime createdAt;
}
