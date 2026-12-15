package edu.fjut.clubactivity.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.user.entity.Role;
import org.apache.ibatis.annotations.Mapper;

/** 角色基础映射，角色编码由初始化数据预先写入。 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {
}
