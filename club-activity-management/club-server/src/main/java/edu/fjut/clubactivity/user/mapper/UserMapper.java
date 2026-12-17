package edu.fjut.clubactivity.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 用户基础映射，提供行锁读取供回调与角色变更使用。 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    /** 锁定用户行，避免同一用户被并发创建社团或交接负责人。 */
    @Select("select * from sys_user where id = #{id} for update")
    User selectForUpdate(long id);
    /** 按学号锁定用户行，用于注册时防止同一学号并发创建。 */
    @Select("select * from sys_user where student_no = #{studentNo} for update")
    User selectByStudentNoForUpdate(String studentNo);
}

