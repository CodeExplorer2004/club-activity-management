package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityAudit;
import org.apache.ibatis.annotations.Mapper;

/** 活动审核记录的基础增删改查映射。 */
@Mapper
public interface ActivityAuditMapper extends BaseMapper<ActivityAudit> {
}
