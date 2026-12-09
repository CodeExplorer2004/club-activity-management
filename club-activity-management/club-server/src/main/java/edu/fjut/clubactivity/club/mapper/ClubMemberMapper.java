package edu.fjut.clubactivity.club.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.club.entity.ClubMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ClubMemberMapper extends BaseMapper<ClubMember> {
}
