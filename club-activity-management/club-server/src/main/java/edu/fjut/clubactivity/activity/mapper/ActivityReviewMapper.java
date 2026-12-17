package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.math.BigDecimal;

/** 活动评价的基础映射，并提供按活动求平均分的聚合查询。 */
@Mapper
public interface ActivityReviewMapper extends BaseMapper<ActivityReview> {
    /** 计算该活动全部评价的平均分，无评价时由数据库返回 null。 */
    @Select("select avg(score) from activity_review where activity_id = #{activityId}")
    BigDecimal averageScore(long activityId);
}
