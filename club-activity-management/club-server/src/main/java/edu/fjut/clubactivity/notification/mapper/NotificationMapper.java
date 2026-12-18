package edu.fjut.clubactivity.notification.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.notification.entity.Notification;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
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
