package edu.fjut.clubactivity.dashboard.mapper;

import edu.fjut.clubactivity.dashboard.vo.DashboardVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DashboardMapper {
    @Select("""
            select c.id as club_id, c.club_name, count(a.id) as activity_count
            from club_info c join activity_info a on a.club_id = c.id
            where c.status = #{clubStatus} and a.audit_status = #{auditStatus}
            group by c.id, c.club_name
            order by activity_count desc, c.id asc
            """)
    List<DashboardVO.ClubActivityCount> selectClubActivityCounts(String clubStatus, String auditStatus);
}
