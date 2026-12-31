package edu.fjut.clubactivity.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.fjut.clubactivity.activity.entity.ActivityAttachment;
import edu.fjut.clubactivity.activity.vo.ActivityAttachmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ActivityAttachmentMapper extends BaseMapper<ActivityAttachment> {
    @Select("""
            select f.id, f.category, f.original_name, f.size_bytes, u.real_name as uploader_name, f.uploaded_at
            from activity_attachment f join sys_user u on u.id = f.uploader_id
            where f.activity_id = #{activityId}
            order by f.uploaded_at desc, f.id desc
            """)
    Page<ActivityAttachmentVO> list(Page<ActivityAttachmentVO> page, @Param("activityId") long activityId);
}
