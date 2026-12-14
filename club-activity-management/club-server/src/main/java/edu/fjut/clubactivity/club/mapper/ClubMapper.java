package edu.fjut.clubactivity.club.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.club.entity.Club;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ClubMapper extends BaseMapper<Club> {
    @Select("select * from club_info where id = #{id} for update")
    Club selectForUpdate(long id);
}
