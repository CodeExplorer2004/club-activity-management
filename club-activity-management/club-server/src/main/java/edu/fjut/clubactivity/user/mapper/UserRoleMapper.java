package edu.fjut.clubactivity.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.user.entity.UserRole;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 用户角色关联映射，提供角色编码查询与存在性判断。 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {

    /** 查询某个用户的全部角色编码，按角色 ID 升序。 */
    @Select("""
            select r.role_code
            from sys_role r
            join sys_user_role ur on ur.role_id = r.id
            where ur.user_id = #{userId}
            order by r.id
            """)
    List<String> selectRoleCodes(long userId);

    /** 判断某用户是否拥有指定角色编码。 */
    @Select("""
            select count(*)
            from sys_user_role ur
            join sys_role r on r.id = ur.role_id
            where ur.user_id = #{userId} and r.role_code = #{roleCode}
            """)
    int countRole(long userId, String roleCode);
}
