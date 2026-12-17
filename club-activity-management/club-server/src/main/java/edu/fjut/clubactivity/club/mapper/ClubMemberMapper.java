package edu.fjut.clubactivity.club.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.club.entity.ClubMember;
import org.apache.ibatis.annotations.Mapper;

/** 社团成员关系的基础增删改查映射。 */
@Mapper
public interface ClubMemberMapper extends BaseMapper<ClubMember> {
}
