package edu.fjut.clubactivity.club.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.ClubUpdateDTO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.entity.JoinApplication;
import edu.fjut.clubactivity.club.enums.JoinApplicationStatus;
import edu.fjut.clubactivity.club.mapper.JoinApplicationMapper;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.enums.MemberRole;
import edu.fjut.clubactivity.club.enums.MemberStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.vo.AdminClubVO;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.service.UserRoleService;
import java.util.List;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ClubServiceImpl implements ClubService {

    private final ClubMapper clubMapper;
    private final ClubMemberMapper clubMemberMapper;
    private final UserMapper userMapper;
    private final UserRoleService userRoleService;
    private final Clock clock;
    private final JoinApplicationMapper applications;

    public ClubServiceImpl(ClubMapper clubMapper,
                       ClubMemberMapper clubMemberMapper,
                       UserMapper userMapper,
                       UserRoleService userRoleService, Clock clock, JoinApplicationMapper applications) {
        this.clubMapper = clubMapper;
        this.clubMemberMapper = clubMemberMapper;
        this.userMapper = userMapper;
        this.userRoleService = userRoleService;
        this.clock = clock;
        this.applications = applications;
    }

    @Transactional
    @Override
    public long create(ClubAddDTO request, long adminId) {
        // 与负责人交接共用用户行锁，取得锁后才建立角色查询快照。
        User leader = userMapper.selectForUpdate(request.leaderUserId());
        if (!userRoleService.hasRole(adminId, RoleCode.ADMIN)) {
            throw BusinessException.forbidden("只有管理员可以创建社团");
        }
        if (leader == null || !Boolean.TRUE.equals(leader.getEnabled())
                || !userRoleService.hasRole(leader.getId(), RoleCode.STUDENT)) {
            throw BusinessException.badRequest("只能选择已启用的学生作为负责人");
        }
        Long sameNameCount = clubMapper.selectCount(Wrappers.<Club>lambdaQuery()
                .eq(Club::getClubName, request.name().trim()));
        if (sameNameCount > 0) {
            throw BusinessException.badRequest("社团名称已经存在");
        }

        Club club = new Club();
        club.setClubName(request.name().trim());
        club.setDescription(request.description().trim());
        club.setLeaderUserId(leader.getId());
        club.setStatus(ClubStatus.ACTIVE.code());
        try {
            clubMapper.insert(club);
        } catch (DuplicateKeyException exception) {
            throw BusinessException.badRequest("社团名称已经存在");
        }

        userRoleService.grantIfAbsent(leader.getId(), RoleCode.LEADER);

        ClubMember member = new ClubMember();
        member.setClubId(club.getId());
        member.setUserId(leader.getId());
        member.setMemberRole(MemberRole.LEADER.code());
        member.setStatus(MemberStatus.ACTIVE.code());
        try {
            clubMemberMapper.insert(member);
        } catch (DuplicateKeyException exception) {
            throw BusinessException.badRequest("已经是该社团成员");
        }
        return club.getId();
    }

    @Override
    @Transactional
    public void transferLeader(long clubId, long nextLeaderId, long adminId) {
        Club club = clubMapper.selectForUpdate(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) throw BusinessException.notFound("社团不存在或已停用");
        long previousId = club.getLeaderUserId();
        if (previousId == nextLeaderId) throw BusinessException.badRequest("请选择不同的新负责人");
        // 同一人的多社团交接串行检查角色；双方用户按 ID 顺序加锁，避免相互交接时倒序等待。
        User lower = userMapper.selectForUpdate(Math.min(previousId, nextLeaderId));
        User higher = userMapper.selectForUpdate(Math.max(previousId, nextLeaderId));
        User next = nextLeaderId < previousId ? lower : higher;
        if (next == null || !Boolean.TRUE.equals(next.getEnabled()) || !userRoleService.hasRole(nextLeaderId, RoleCode.STUDENT)) {
            throw BusinessException.badRequest("只能选择已启用的学生作为负责人");
        }
        clubMapper.update(null, Wrappers.<Club>lambdaUpdate().eq(Club::getId, clubId).set(Club::getLeaderUserId, nextLeaderId));
        clubMemberMapper.update(null, Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, previousId).set(ClubMember::getStatus, MemberStatus.LEFT.code()));
        ClubMember nextMember = clubMemberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId).eq(ClubMember::getUserId, nextLeaderId));
        if (nextMember == null) {
            nextMember = new ClubMember();
            nextMember.setClubId(clubId);
            nextMember.setUserId(nextLeaderId);
        }
        if (!MemberStatus.ACTIVE.code().equals(nextMember.getStatus())) nextMember.setJoinedAt(LocalDateTime.now(clock));
        nextMember.setStatus(MemberStatus.ACTIVE.code());
        nextMember.setMemberRole(MemberRole.LEADER.code());
        if (nextMember.getId() == null) clubMemberMapper.insert(nextMember);
        else clubMemberMapper.updateById(nextMember);
        userRoleService.grantIfAbsent(nextLeaderId, RoleCode.LEADER);
        applications.update(null, Wrappers.<JoinApplication>lambdaUpdate().eq(JoinApplication::getClubId, clubId)
                .eq(JoinApplication::getUserId, nextLeaderId).eq(JoinApplication::getStatus, JoinApplicationStatus.PENDING.code())
                .set(JoinApplication::getStatus, JoinApplicationStatus.APPROVED.code())
                .set(JoinApplication::getReviewReason, "管理员交接负责人时通过入社申请")
                .set(JoinApplication::getReviewedBy, adminId).set(JoinApplication::getReviewedAt, LocalDateTime.now(clock)));
        if (clubMapper.selectCount(Wrappers.<Club>lambdaQuery().eq(Club::getLeaderUserId, previousId)) == 0) {
            userRoleService.revoke(previousId, RoleCode.LEADER);
        }
    }

    @Override
    public void update(long clubId, ClubUpdateDTO request) {
        if (clubMapper.selectById(clubId) == null) throw BusinessException.notFound("社团不存在");
        String name = request.name().trim();
        if (clubMapper.selectCount(Wrappers.<Club>lambdaQuery().eq(Club::getClubName, name).ne(Club::getId, clubId)) > 0) {
            throw BusinessException.badRequest("社团名称已经存在");
        }
        try {
            clubMapper.update(null, Wrappers.<Club>lambdaUpdate().eq(Club::getId, clubId)
                    .set(Club::getClubName, name).set(Club::getDescription, request.description().trim()));
        } catch (DuplicateKeyException conflict) {
            throw BusinessException.badRequest("社团名称已经存在");
        }
    }

    @Override
    public PageResult<ClubVO> listPublished(PageQuery query) {
        return PageResult.from(clubMapper.selectPage(query.toPage(), Wrappers.<Club>lambdaQuery()
                .eq(Club::getStatus, ClubStatus.ACTIVE.code())
                .orderByDesc(Club::getCreatedAt).orderByDesc(Club::getId))).map(this::toResponse);
    }

    @Override
    public PageResult<AdminClubVO> listForAdmin(PageQuery query) {
        var result = PageResult.from(clubMapper.selectPage(query.toPage(), Wrappers.<Club>lambdaQuery()
                .orderByDesc(Club::getCreatedAt).orderByDesc(Club::getId)));
        if (result.records().isEmpty()) return new PageResult<>(List.of(), result.total(), result.page(), result.size());
        List<Long> leaderIds = result.records().stream().map(Club::getLeaderUserId).distinct().toList();
        Map<Long, User> leaders = userMapper.selectByIds(leaderIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return result.map(club -> {
            User leader = leaders.get(club.getLeaderUserId());
            return new AdminClubVO(club.getId(), club.getClubName(), club.getDescription(), club.getLeaderUserId(),
                    leader.getStudentNo(), leader.getRealName(), club.getStatus());
        });
    }

    @Override
    public PageResult<ClubVO> listForLeader(long leaderId, PageQuery query, String keyword) {
        var filter = Wrappers.<Club>lambdaQuery().eq(Club::getLeaderUserId, leaderId)
                .eq(Club::getStatus, ClubStatus.ACTIVE.code())
                .orderByDesc(Club::getCreatedAt).orderByDesc(Club::getId);
        if (StringUtils.hasText(keyword)) filter.like(Club::getClubName, keyword.trim());
        return PageResult.from(clubMapper.selectPage(query.toPage(), filter)).map(this::toResponse);
    }

    @Override
    public ClubVO detail(long clubId) {
        Club club = clubMapper.selectById(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) {
            throw BusinessException.notFound("社团不存在或已停用");
        }
        return toResponse(club);
    }

    @Override
    public void requireLeader(long clubId, long userId) {
        Club club = clubMapper.selectById(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) {
            throw BusinessException.notFound("社团不存在或已停用");
        }
        if (!Long.valueOf(userId).equals(club.getLeaderUserId())) {
            throw BusinessException.forbidden("只能管理自己负责的社团");
        }
    }

    private ClubVO toResponse(Club club) {
        return new ClubVO(
                club.getId(), club.getClubName(), club.getDescription(),
                club.getLeaderUserId(), club.getStatus());
    }

}
