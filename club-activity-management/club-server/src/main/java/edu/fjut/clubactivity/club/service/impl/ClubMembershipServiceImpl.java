package edu.fjut.clubactivity.club.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.enums.MemberStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.service.ClubMembershipService;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.vo.ClubMemberVO;
import edu.fjut.clubactivity.club.vo.MyClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClubMembershipServiceImpl implements ClubMembershipService {
    private final ClubMemberMapper members;
    private final ClubMapper clubs;
    private final UserMapper users;
    private final ClubService clubService;

    public ClubMembershipServiceImpl(ClubMemberMapper members, ClubMapper clubs, UserMapper users, ClubService clubService) {
        this.members = members;
        this.clubs = clubs;
        this.users = users;
        this.clubService = clubService;
    }

    /** 成员退出社团；锁社团行串行化退出与负责人交接，防止负责人离场时社团失去负责人。 */
    @Override
    @Transactional
    public void leave(long clubId, long userId) {
        Club club = clubs.selectForUpdate(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) throw BusinessException.notFound("社团不存在或已停用");
        if (club.getLeaderUserId() == userId) throw BusinessException.badRequest("负责人请先由管理员交接后再退出");
        int updated = members.update(null, Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId).eq(ClubMember::getStatus, MemberStatus.ACTIVE.code())
                .set(ClubMember::getStatus, MemberStatus.LEFT.code()));
        if (updated == 0) throw BusinessException.badRequest("当前不是该社团的有效成员");
    }

    /** 负责人移除本社团有效成员；负责人本人不可被移除，需先由管理员交接。 */
    @Override
    @Transactional
    public void remove(long clubId, long leaderId, long userId) {
        Club club = clubs.selectForUpdate(clubId);
        if (club == null || !ClubStatus.ACTIVE.code().equals(club.getStatus())) throw BusinessException.notFound("社团不存在或已停用");
        if (club.getLeaderUserId() != leaderId) throw BusinessException.forbidden("只能管理自己负责的社团");
        if (club.getLeaderUserId() == userId) throw BusinessException.badRequest("不能移除社团负责人，请先交接");
        int updated = members.update(null, Wrappers.<ClubMember>lambdaUpdate().eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, userId).eq(ClubMember::getStatus, MemberStatus.ACTIVE.code())
                .set(ClubMember::getStatus, MemberStatus.LEFT.code()));
        if (updated == 0) throw BusinessException.badRequest("该用户不是本社团的有效成员");
    }

    /** 负责人分页查看本社团有效成员，按加入时间倒序，并批量补齐成员用户信息。 */
    @Override
    public PageResult<ClubMemberVO> listForLeader(long clubId, long leaderId, PageQuery query) {
        clubService.requireLeader(clubId, leaderId);
        var page = PageResult.from(members.selectPage(query.toPage(), Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId).eq(ClubMember::getStatus, MemberStatus.ACTIVE.code())
                .orderByDesc(ClubMember::getJoinedAt).orderByDesc(ClubMember::getId)));
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        var userMap = users.selectByIds(page.records().stream().map(ClubMember::getUserId).toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return page.map(member -> {
            User user = userMap.get(member.getUserId());
            return new ClubMemberVO(user.getId(), user.getStudentNo(), user.getRealName(), member.getMemberRole(), member.getJoinedAt());
        });
    }

    /** 分页查询用户加入的有效社团；通过 exists 条件排除已停用社团，避免展示失效社团。 */
    @Override
    public PageResult<MyClubVO> listForUser(long userId, PageQuery query) {
        var page = PageResult.from(members.selectPage(query.toPage(), Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getUserId, userId).eq(ClubMember::getStatus, MemberStatus.ACTIVE.code())
                .exists("select 1 from club_info c where c.id = club_member.club_id and c.status = {0}", ClubStatus.ACTIVE.code())
                .orderByDesc(ClubMember::getJoinedAt).orderByDesc(ClubMember::getId)));
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        var clubMap = clubs.selectByIds(page.records().stream().map(ClubMember::getClubId).distinct().toList())
                .stream().collect(Collectors.toMap(Club::getId, Function.identity()));
        return page.map(member -> {
            Club club = clubMap.get(member.getClubId());
            return new MyClubVO(club.getId(), club.getClubName(), club.getDescription(), member.getMemberRole(), member.getJoinedAt(), club.getLogoUrl());
        });
    }
}
