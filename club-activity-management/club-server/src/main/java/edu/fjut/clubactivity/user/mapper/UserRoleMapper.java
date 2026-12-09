package edu.fjut.clubactivity.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.user.entity.UserRole;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    @Select("""
            select r.role_code
            from sys_role r
            join sys_user_role ur on ur.role_id = r.id
            where ur.user_id = #{userId}
            order by r.id
            """)
    // 查某个用户的所有角色编码
    List<String> selectRoleCodes(long userId);

    @Select("""
            select count(*)
            from sys_user_role ur
            join sys_role r on r.id = ur.role_id
            where ur.user_id = #{userId} and r.role_code = #{roleCode}
            """)
    // 判断某用户是否有某角色
    int countRole(long userId, String roleCode);
}
