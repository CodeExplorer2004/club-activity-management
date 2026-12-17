package edu.fjut.clubactivity.club.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.vo.AdminClubVO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.user.service.UserRoleService;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClubServiceTest {

    @Autowired private ClubService clubService;
    @Autowired private UserRoleService userRoleService;
    @Autowired private AuthService authService;
    @Autowired private UserMapper userMapper;
    @Autowired private ClubMemberMapper clubMemberMapper;
    @Autowired private ClubMapper clubMapper;

    @Test
    void adminCreatesClubAndAssignsLeaderRoleAndMembership() {
        long leaderId = authService.register(new UserRegisterDTO("2026100101", "社团负责人", "Password123"));
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();

        long clubId = clubService.create(
                new ClubAddDTO("人工智能协会", "学习和交流人工智能技术", leaderId), adminId);

        assertThat(userRoleService.hasRole(leaderId, RoleCode.LEADER)).isTrue();
        ClubMember leader = clubMemberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, leaderId));
        assertThat(leader.getMemberRole()).isEqualTo("LEADER");
        assertThat(clubService.listPublished(new PageQuery(1, 100), "").records()).extracting("name")
                .contains("人工智能协会");
        AdminClubVO created = clubService.listForAdmin(new PageQuery(1, 100)).records().stream()
                .filter(club -> club.id() == clubId)
                .findFirst()
                .orElseThrow();
        assertThat(created.leaderName()).isEqualTo("社团负责人");
        assertThat(created.leaderStudentNo()).isEqualTo("2026100101");
    }

    @Test
    void inactiveClubIsHiddenFromPublicList() {
        long leaderId = authService.register(new UserRegisterDTO("2026100102", "停用负责人", "Password123"));
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        long clubId = clubService.create(
                new ClubAddDTO("待停用社团", "不会公开展示", leaderId), adminId);

        Club club = clubMapper.selectById(clubId);
        club.setStatus("INACTIVE");
        clubMapper.updateById(club);

        assertThat(clubService.listPublished(new PageQuery(1, 100), "").records()).extracting("id").doesNotContain(clubId);
    }

    @Test
    void leaderListRestrictsOwnerStatusAndKeywordAndPreservesEmptyPageTotal() {
        long leaderId = authService.register(new UserRegisterDTO("2026100103", "page leader", "Password123"));
        long otherId = authService.register(new UserRegisterDTO("2026100104", "other leader", "Password123"));
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        long visible = clubService.create(new ClubAddDTO("visible page club", "description", leaderId), adminId);
        long hidden = clubService.create(new ClubAddDTO("hidden page club", "description", leaderId), adminId);
        clubService.create(new ClubAddDTO("other page club", "description", otherId), adminId);
        Club inactive = clubMapper.selectById(hidden);
        inactive.setStatus("INACTIVE");
        clubMapper.updateById(inactive);
        var page = clubService.listForLeader(leaderId, new PageQuery(1, 1), "page");
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.records()).extracting("id").containsExactly(visible);
        var empty = clubService.listForLeader(leaderId, new PageQuery(2, 1), "page");
        assertThat(empty.records()).isEmpty();
        assertThat(empty.total()).isEqualTo(1);
        assertThat(clubService.listForLeader(leaderId, new PageQuery(1, 10), "missing").total()).isZero();
    }

    @Test
    void accountWithoutStudentRoleCannotBeAssignedAsClubLeader() {
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();

        assertThatThrownBy(() -> clubService.create(
                new ClubAddDTO("错误负责人社团", "管理员不能作为学生负责人", adminId), adminId))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能选择已启用的学生作为负责人");
    }
}
