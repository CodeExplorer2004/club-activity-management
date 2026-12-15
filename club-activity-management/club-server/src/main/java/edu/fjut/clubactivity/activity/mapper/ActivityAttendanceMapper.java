package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityAttendance;
import org.apache.ibatis.annotations.Mapper;

/** 活动签到记录的基础增删改查映射，签到逻辑由服务层结合报名状态完成。 */
@Mapper
public interface ActivityAttendanceMapper extends BaseMapper<ActivityAttendance> {
}
