package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ActivityRegistrationMapper extends BaseMapper<ActivityRegistration> {
    /** 当前读：活动锁之后读取，避免 MySQL REPEATABLE READ 快照保留旧状态。 */
    @Select("select * from activity_registration where id = #{id} for update")
    ActivityRegistration selectForUpdate(long id);
}
