package edu.fjut.clubactivity.notification.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.notification.dto.AnnouncementAddDTO;
import edu.fjut.clubactivity.notification.entity.Announcement;
import edu.fjut.clubactivity.notification.mapper.AnnouncementMapper;
import edu.fjut.clubactivity.notification.service.AnnouncementService;
import edu.fjut.clubactivity.notification.vo.AnnouncementVO;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.service.UserRoleService;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 按当前角色与社团关系决定阅读及管理范围，不向个人消息表复制公告。 */
@Service
public class AnnouncementServiceImpl implements AnnouncementService {
    private final AnnouncementMapper announcements;
    private final UserRoleService roles;
    private final ClubService clubs;
    private final ClubMapper clubMapper;
    private final Clock clock;

    public AnnouncementServiceImpl(AnnouncementMapper announcements, UserRoleService roles,
                                   ClubService clubs, ClubMapper clubMapper, Clock clock) {
        this.announcements = announcements;
        this.roles = roles;
        this.clubs = clubs;
        this.clubMapper = clubMapper;
        this.clock = clock;
    }

    @Override
    public PageResult<AnnouncementVO> list(long userId, PageQuery page) {
        return PageResult.from(announcements.selectVisiblePage(page.toPage(), userId, roles.hasRole(userId, RoleCode.ADMIN)));
    }

    @Override
    public AnnouncementVO detail(long userId, long id) {
        AnnouncementVO announcement = announcements.selectVisible(userId, roles.hasRole(userId, RoleCode.ADMIN), id);
        if (announcement == null) throw BusinessException.notFound("公告不存在或已不可见");
        return announcement;
    }

    @Override
    public PageResult<AnnouncementVO> manage(long userId, PageQuery page) {
        return PageResult.from(announcements.selectManagedPage(page.toPage(), userId, publisherRole(userId) == RoleCode.ADMIN));
    }

    /** 与停用和交接共用社团行锁，防止校验后社团状态或负责人变化。 */
    @Override
    @Transactional
    public void publish(long userId, AnnouncementAddDTO request) {
        RoleCode role = publisherRole(userId);
        Long clubId = request.clubId();
        if (role == RoleCode.LEADER) {
            if (clubId == null) throw BusinessException.forbidden("只有管理员可以发布全校公告");
            clubs.requireLeaderForUpdate(clubId, userId);
        } else if (clubId != null) {
            Club club = clubMapper.selectForUpdate(clubId);
            if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) {
                throw BusinessException.notFound("社团不存在或已停用");
            }
        }
        Announcement announcement = new Announcement();
        announcement.setClubId(clubId);
        announcement.setTitle(request.title().strip());
        announcement.setContent(request.content().strip());
        announcement.setPublisherId(userId);
        announcement.setPublisherRole(role.code());
        announcement.setPublishedAt(LocalDateTime.now(clock));
        announcements.insert(announcement);
    }

    /** 条件更新只允许首次撤下写入操作人与时间，管理员也能处理停用社团的公告。 */
    @Override
    @Transactional
    public void withdraw(long userId, long id) {
        RoleCode role = publisherRole(userId);
        Announcement announcement = announcements.selectById(id);
        if (announcement == null) throw BusinessException.notFound("公告不存在");
        if (role == RoleCode.LEADER) {
            if (!RoleCode.LEADER.code().equals(announcement.getPublisherRole())) {
                throw BusinessException.forbidden("负责人不能撤下团委公告");
            }
            clubs.requireLeaderForUpdate(announcement.getClubId(), userId);
        }
        int updated = announcements.update(null, Wrappers.<Announcement>lambdaUpdate()
                .eq(Announcement::getId, id).isNull(Announcement::getWithdrawnAt)
                .set(Announcement::getWithdrawnBy, userId).set(Announcement::getWithdrawnAt, LocalDateTime.now(clock)));
        if (updated == 0) throw BusinessException.badRequest("公告已撤下，请刷新列表");
    }

    /** 兼任负责人时优先以管理员身份管理公告。 */
    private RoleCode publisherRole(long userId) {
        if (roles.hasRole(userId, RoleCode.ADMIN)) return RoleCode.ADMIN;
        if (roles.hasRole(userId, RoleCode.LEADER)) return RoleCode.LEADER;
        throw BusinessException.forbidden("仅管理员或社团负责人可以管理公告");
    }
}
