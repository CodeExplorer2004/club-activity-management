package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {
    /** 名额检查与写入共用此事务锁，活动结束前的取消与签到也遵循相同锁顺序。 */
    @Select("select * from activity_info where id = #{id} for update")
    Activity selectForUpdate(long id);
}
