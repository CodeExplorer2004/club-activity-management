package edu.fjut.clubactivity.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    @Select("select * from sys_user where id = #{id} for update")
    User selectForUpdate(long id);
    @Select("select * from sys_user where student_no = #{studentNo} for update")
    User selectByStudentNoForUpdate(String studentNo);
}

