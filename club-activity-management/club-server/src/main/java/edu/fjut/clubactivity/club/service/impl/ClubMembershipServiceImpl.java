package edu.fjut.clubactivity.club.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.enums.MemberStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.service.ClubMembershipService;
import edu.fjut.clubactivity.club.vo.MyClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ClubMembershipServiceImpl implements ClubMembershipService {
    private final ClubMemberMapper members;
    private final ClubMapper clubs;

    public ClubMembershipServiceImpl(ClubMemberMapper members, ClubMapper clubs) {
        this.members = members;
        this.clubs = clubs;
    }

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
            return new MyClubVO(club.getId(), club.getClubName(), club.getDescription(), member.getMemberRole(), member.getJoinedAt());
        });
    }
}
