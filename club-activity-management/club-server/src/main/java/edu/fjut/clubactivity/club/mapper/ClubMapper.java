package edu.fjut.clubactivity.club.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.club.entity.Club;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 社团基础映射，提供行锁读取以串行化成员与负责人变更。 */
@Mapper
public interface ClubMapper extends BaseMapper<Club> {
    /** 锁定社团行，用于入社审批、退出与负责人交接之间串行化。 */
    @Select("select * from club_info where id = #{id} for update")
    Club selectForUpdate(long id);
}
