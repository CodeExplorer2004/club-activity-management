package edu.fjut.clubactivity.notification.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.fjut.clubactivity.notification.entity.Announcement;
import edu.fjut.clubactivity.notification.vo.AnnouncementVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 将受众和管理范围放在分页前处理，联查发布人当前姓名及社团名称。 */
@Mapper
public interface AnnouncementMapper extends BaseMapper<Announcement> {
    String SELECT_COLUMNS = """
            select a.id, a.title, a.content, a.club_id, c.club_name, u.real_name as publisher_name,
                   a.publisher_role, a.published_at, a.withdrawn_at
            from announcement a join sys_user u on u.id = a.publisher_id
            left join club_info c on c.id = a.club_id
            """;
    String VISIBLE = """
            where a.withdrawn_at is null
            <if test="!admin">
              and (a.club_id is null or (c.status = 'ACTIVE' and exists (
                select 1 from club_member m
                where m.club_id = a.club_id and m.user_id = #{userId} and m.status = 'ACTIVE'
              )))
            </if>
            """;
    String NEWEST_FIRST = " order by a.published_at desc, a.id desc";

    /** 详情与列表共用可见性条件，退社或公告撤下后不能通过旧链接查看。 */
    @Select("<script>" + SELECT_COLUMNS + VISIBLE + " and a.id = #{id}</script>")
    AnnouncementVO selectVisible(@Param("userId") long userId, @Param("admin") boolean admin, @Param("id") long id);

    @Select("<script>" + SELECT_COLUMNS + VISIBLE + NEWEST_FIRST + "</script>")
    Page<AnnouncementVO> selectVisiblePage(Page<AnnouncementVO> page, @Param("userId") long userId, @Param("admin") boolean admin);

    /** 负责人可接管前任的社团公告，但没有团委发布的公告管理权。 */
    @Select("<script>" + SELECT_COLUMNS + """
            <if test="!admin">
              where a.publisher_role = 'LEADER' and c.status = 'ACTIVE' and c.leader_user_id = #{userId}
            </if>
            """ + NEWEST_FIRST + "</script>")
    Page<AnnouncementVO> selectManagedPage(Page<AnnouncementVO> page, @Param("userId") long userId, @Param("admin") boolean admin);
}
