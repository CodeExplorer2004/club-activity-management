package edu.fjut.clubactivity.club.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.club.entity.JoinApplication;
import org.apache.ibatis.annotations.Mapper;

/** 入社申请的基础增删改查映射。 */
@Mapper
public interface JoinApplicationMapper extends BaseMapper<JoinApplication> {
}
