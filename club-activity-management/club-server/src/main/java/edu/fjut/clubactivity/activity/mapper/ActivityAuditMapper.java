package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.fjut.clubactivity.activity.entity.ActivityAudit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.fjut.clubactivity.activity.vo.ActivityAuditVO;

/** 活动审核记录的基础增删改查映射。 */
@Mapper
public interface ActivityAuditMapper extends BaseMapper<ActivityAudit> {
    /** 按时间及ID稳定倒序分页，仅读取审核人当前姓名，不返回用户实体。 */
    @Select("""
            select h.id, h.decision, h.reason, h.audited_at, u.real_name as auditor_name
            from activity_audit h left join sys_user u on u.id = h.auditor_id
            where h.activity_id = #{activityId}
            order by h.audited_at desc, h.id desc
            """)
    Page<ActivityAuditVO> selectHistory(Page<ActivityAuditVO> page, @Param("activityId") long activityId);
}
