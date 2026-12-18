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
    /** 用户主键，供会话、角色及业务记录关联。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 唯一登录标识；学生为十位数字学号，演示管理员使用 admin。 */
    private String studentNo;
    /** 用户姓名，可由本人在个人资料页修改。 */
    private String realName;
    /** BCrypt 密码哈希；不返回前端，也不纳入 toString 输出。 */
    @ToString.Exclude
    private String passwordHash;
    /** 账号启用状态；封禁不删除角色和业务记录，解封后需重新登录。 */
    private Boolean enabled;
    /** 本人头像的同源相对 URL；为空时由前端展示姓名首字。 */
    private String avatarUrl;
    /** 注册或初始化时的创建时间。 */
    private LocalDateTime createdAt;
}
