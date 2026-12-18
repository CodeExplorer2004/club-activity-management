package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.fjut.clubactivity.activity.vo.AdminActivityRecordVO;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {
    /** 名额检查与写入共用此事务锁，活动结束前的取消与签到也遵循相同锁顺序。 */
    @Select("select * from activity_info where id = #{id} for update")
    Activity selectForUpdate(long id);
    /** 先按当前状态、标题/社团过滤并聚合真实处理时间，再由分页插件在数据库分页；不限制社团启用状态。 */
    @Select("""
            <script>
            select a.id, a.title, c.club_name, a.audit_status,
                   case when a.audit_status = 'CANCELLED' then a.cancelled_at else h.audited_at end as last_processed_at
            from activity_info a join club_info c on c.id = a.club_id
            left join (select activity_id, max(audited_at) as audited_at from activity_audit group by activity_id) h
                   on h.activity_id = a.id
            where a.audit_status in ('APPROVED', 'REJECTED', 'CANCELLED')
            <if test="status != 'ALL'">and a.audit_status = #{status}</if>
            <if test="keyword != ''">and (a.title like #{keywordPattern} or c.club_name like #{keywordPattern})</if>
            order by case when (case when a.audit_status = 'CANCELLED' then a.cancelled_at else h.audited_at end)
                          is null then 1 else 0 end,
                     last_processed_at desc, a.id desc
            </script>
            """)
    Page<AdminActivityRecordVO> selectProcessed(Page<AdminActivityRecordVO> page, @Param("status") String status,
                                               @Param("keyword") String keyword, @Param("keywordPattern") String keywordPattern);
}
