package edu.fjut.clubactivity.notification.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.notification.entity.Notification;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
/** 消息数据访问；普通查询及更新由服务层附加接收人条件。 */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
    /** 按业务确定的非空接收人列表批量写入；消息类型、标题和正文通过绑定参数传入。 */
    @Insert("""
            <script>
            INSERT INTO notification(user_id, type, title, content, is_read) VALUES
            <foreach collection="users" item="user" separator=",">
            (#{user}, #{type}, #{title}, #{content}, FALSE)
            </foreach>
            </script>
            """)
    int insertForUsers(@Param("users") List<Long> users, @Param("type") String type,
            @Param("title") String title, @Param("content") String content);
}
