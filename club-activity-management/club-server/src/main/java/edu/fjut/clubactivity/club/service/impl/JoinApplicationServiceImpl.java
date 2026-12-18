package edu.fjut.clubactivity.club.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.entity.JoinApplication;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.enums.JoinApplicationStatus;
import edu.fjut.clubactivity.club.enums.MemberRole;
import edu.fjut.clubactivity.club.enums.MemberStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.mapper.JoinApplicationMapper;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.club.vo.JoinApplicationVO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import edu.fjut.clubactivity.notification.service.NotificationService;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JoinApplicationServiceImpl implements JoinApplicationService {

    private final JoinApplicationMapper applicationMapper;
    private final ClubMemberMapper memberMapper;
    private final ClubMapper clubMapper;
    private final UserMapper userMapper;
    private final Clock businessClock;
    private final NotificationService notifications;

    public JoinApplicationServiceImpl(JoinApplicationMapper applicationMapper,
                                  ClubMemberMapper memberMapper,
                                  ClubMapper clubMapper,
                                  UserMapper userMapper,
                                  Clock businessClock, NotificationService notifications) {
        this.notifications = notifications;
        this.applicationMapper = applicationMapper;
        this.memberMapper = memberMapper;
        this.clubMapper = clubMapper;
        this.userMapper = userMapper;
        this.businessClock = businessClock;
    }

    /** 学生申请加入启用中的社团；锁社团行串行检查成员与待审申请，唯一约束兜底并发重复提交。 */
    @Transactional
    @Override
    public long apply(long clubId, long userId, String reason) {
        Club club = clubMapper.selectForUpdate(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) {
            throw BusinessException.notFound("社团不存在或已停用");
        }
        Long memberCount = memberMapper.selectCount(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId)
                .eq(ClubMember::getStatus, MemberStatus.ACTIVE.code()));
        if (memberCount > 0) {
            throw BusinessException.badRequest("已经是该社团成员");
        }
        Long pendingCount = applicationMapper.selectCount(Wrappers.<JoinApplication>lambdaQuery()
                .eq(JoinApplication::getClubId, clubId)
                .eq(JoinApplication::getUserId, userId)
                .eq(JoinApplication::getStatus, JoinApplicationStatus.PENDING.code()));
        if (pendingCount > 0) {
            throw BusinessException.badRequest("已经存在待审核的入社申请");
        }

        JoinApplication application = new JoinApplication();
        application.setClubId(clubId);
        application.setUserId(userId);
        application.setApplyReason(reason.trim());
        application.setStatus(JoinApplicationStatus.PENDING.code());
        try {
            applicationMapper.insert(application);
        } catch (DuplicateKeyException exception) {
            // pending_marker 唯一约束负责关闭“两个请求同时通过先查后插”的竞态窗口。
            throw BusinessException.badRequest("已经存在待审核的入社申请");
        }
        return application.getId();
    }

    /** 与审批、交接及重新申请共用社团锁；条件更新保证竞争中只有一方能处理原待审记录。 */
    @Transactional
    @Override
    public void withdraw(long applicationId, long userId) {
        JoinApplication application = applicationMapper.selectById(applicationId);
        if (application == null) throw BusinessException.notFound("入社申请不存在");
        if (application.getUserId() != userId) throw BusinessException.forbidden("只能撤回自己的入社申请");
        clubMapper.selectForUpdate(application.getClubId());
        int updated = applicationMapper.update(null, Wrappers.<JoinApplication>lambdaUpdate()
                .eq(JoinApplication::getId, applicationId).eq(JoinApplication::getStatus, JoinApplicationStatus.PENDING.code())
                .set(JoinApplication::getStatus, JoinApplicationStatus.WITHDRAWN.code()));
        if (updated == 0) throw BusinessException.badRequest("只有待审核的入社申请可以撤回，请刷新状态");
    }

    /** 负责人审批入团申请；锁社团行后以状态条件更新，通过时激活成员关系，防止重复处理。 */
    @Transactional
    @Override
    public void decide(long applicationId, long leaderId, JoinApplicationAuditDTO request) {
        JoinApplication application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw BusinessException.notFound("入社申请不存在");
        }
        Club currentClub = clubMapper.selectForUpdate(application.getClubId());
        if (currentClub == null || !ClubStatus.ACTIVE.code().equals(currentClub.getStatus())) {
            throw BusinessException.notFound("社团不存在或已停用");
        }
        if (currentClub.getLeaderUserId() != leaderId) throw BusinessException.forbidden("只能管理自己负责的社团");
        if (!JoinApplicationStatus.PENDING.code().equals(application.getStatus())) {
            throw BusinessException.badRequest("该申请已经处理");
        }
        if (request.decision() == AuditDecision.REJECT
                && (request.reason() == null || request.reason().isBlank())) {
            throw BusinessException.badRequest("驳回申请时必须填写理由");
        }

        String nextStatus = request.decision() == AuditDecision.APPROVE ? JoinApplicationStatus.APPROVED.code() : JoinApplicationStatus.REJECTED.code();
        int updated = applicationMapper.update(null, Wrappers.<JoinApplication>lambdaUpdate()
                .set(JoinApplication::getStatus, nextStatus)
                .set(JoinApplication::getReviewReason,
                        request.reason() == null ? null : request.reason().trim())
                .set(JoinApplication::getReviewedBy, leaderId)
                .set(JoinApplication::getReviewedAt, LocalDateTime.now(businessClock))
                .eq(JoinApplication::getId, applicationId)
                .eq(JoinApplication::getStatus, JoinApplicationStatus.PENDING.code()));
        if (updated == 0) {
            throw BusinessException.badRequest("该申请已经处理");
        }

        if (JoinApplicationStatus.APPROVED.code().equals(nextStatus)) {
            activateMembership(application.getClubId(), application.getUserId());
        }
        boolean approved = JoinApplicationStatus.APPROVED.code().equals(nextStatus);
        notifications.send(List.of(application.getUserId()), approved ? "JOIN_APPROVED" : "JOIN_REJECTED",
                approved ? "入社申请已通过" : "入社申请已驳回",
                "社团：" + currentClub.getClubName() + (approved ? "，你的入社申请已通过。" : "，驳回原因：" + request.reason().trim()));
    }

    /** 状态和社团归属均在分页前过滤，ALL 也不能越过本人负责社团的范围。 */
    @Override
    public PageResult<JoinApplicationVO> listForLeader(long leaderId, PageQuery query, String status) {
        if (!"ALL".equals(status) && Arrays.stream(JoinApplicationStatus.values()).noneMatch(value -> value.code().equals(status))) {
            throw BusinessException.badRequest("入社申请状态不正确");
        }
        var filter = Wrappers.<JoinApplication>lambdaQuery()
                .exists("""
                        select 1 from club_info c where c.id = club_join_application.club_id
                        and c.leader_user_id = {0} and c.status = {1}
                        """, leaderId, ClubStatus.ACTIVE.code())
                .eq(!"ALL".equals(status), JoinApplication::getStatus, status)
                .orderByDesc(JoinApplication::getCreatedAt).orderByDesc(JoinApplication::getId);
        return toResponses(PageResult.from(applicationMapper.selectPage(query.toPage(), filter)));
    }

    /** 分页查询用户自己提交的入团申请。 */
    @Override
    public PageResult<JoinApplicationVO> listForUser(long userId, PageQuery query) {
        return toResponses(PageResult.from(applicationMapper.selectPage(query.toPage(), Wrappers.<JoinApplication>lambdaQuery()
                .eq(JoinApplication::getUserId, userId)
                .orderByDesc(JoinApplication::getCreatedAt).orderByDesc(JoinApplication::getId))));
    }

    private void activateMembership(long clubId, long userId) {
        // 锁已有成员行，复用此前退出留下的记录，避免同一(社团,用户)出现多条成员行。
        ClubMember member = memberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId).last("for update"));
        if (member == null) {
            member = new ClubMember();
            member.setClubId(clubId);
            member.setUserId(userId);
        }
        if (!MemberStatus.ACTIVE.code().equals(member.getStatus())) {
            member.setMemberRole(MemberRole.MEMBER.code());
            member.setJoinedAt(LocalDateTime.now(businessClock));
        }
        member.setStatus(MemberStatus.ACTIVE.code());
        if (member.getId() == null) {
            try {
                memberMapper.insert(member);
            } catch (DuplicateKeyException exception) {
                throw BusinessException.badRequest("已经是该社团成员");
            }
        } else {
            memberMapper.updateById(member);
        }
    }

    private PageResult<JoinApplicationVO> toResponses(PageResult<JoinApplication> page) {
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        Map<Long, Club> clubs = clubMapper.selectByIds(page.records().stream().map(JoinApplication::getClubId).distinct().toList())
                .stream().collect(Collectors.toMap(Club::getId, Function.identity()));
        Map<Long, User> users = userMapper.selectByIds(page.records().stream().map(JoinApplication::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return page.map(application -> {
            Club club = clubs.get(application.getClubId());
            User user = users.get(application.getUserId());
            return new JoinApplicationVO(application.getId(), application.getClubId(), club.getClubName(),
                    application.getUserId(), user.getStudentNo(), user.getRealName(),
                    application.getApplyReason(), application.getStatus(), application.getReviewReason(), application.getCreatedAt());
        });
    }
}
