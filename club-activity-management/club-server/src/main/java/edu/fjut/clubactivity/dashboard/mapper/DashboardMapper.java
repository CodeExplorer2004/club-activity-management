package edu.fjut.clubactivity.dashboard.mapper;

import edu.fjut.clubactivity.dashboard.vo.DashboardVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 管理端统计查询，按社团聚合活动数量。 */
@Mapper
public interface DashboardMapper {
    /** 统计每个已启用社团的指定审核状态活动数，按活动数降序、社团 ID 升序返回。 */
    @Select("""
            select c.id as club_id, c.club_name, count(a.id) as activity_count
            from club_info c join activity_info a on a.club_id = c.id
            where c.status = #{clubStatus} and a.audit_status = #{auditStatus}
            group by c.id, c.club_name
            order by activity_count desc, c.id asc
            """)
    List<DashboardVO.ClubActivityCount> selectClubActivityCounts(String clubStatus, String auditStatus);
}
