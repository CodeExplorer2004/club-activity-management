package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.math.BigDecimal;

@Mapper
public interface ActivityReviewMapper extends BaseMapper<ActivityReview> {
    @Select("select avg(score) from activity_review where activity_id = #{activityId}")
    BigDecimal averageScore(long activityId);
}
