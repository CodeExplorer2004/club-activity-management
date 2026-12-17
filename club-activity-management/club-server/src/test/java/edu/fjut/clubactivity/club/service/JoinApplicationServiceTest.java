package edu.fjut.clubactivity.club.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.entity.JoinApplication;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.mapper.JoinApplicationMapper;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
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
class JoinApplicationServiceTest {

    @Autowired private JoinApplicationService applicationService;
    @Autowired private ClubService clubService;
    @Autowired private AuthService authService;
    @Autowired private UserMapper userMapper;
    @Autowired private ClubMemberMapper clubMemberMapper;
    @Autowired private JoinApplicationMapper joinApplicationMapper;

    private long clubId;
    private long leaderId;
    private long studentId;
    private long outsiderLeaderId;

    @BeforeEach
    void setUp() {
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        leaderId = authService.register(new UserRegisterDTO(uniqueNo("leader"), "负责人甲", "Password123"));
        outsiderLeaderId = authService.register(new UserRegisterDTO(uniqueNo("other"), "负责人乙", "Password123"));
        studentId = authService.register(new UserRegisterDTO(uniqueNo("student"), "申请学生", "Password123"));
        clubId = clubService.create(new ClubAddDTO(uniqueName("测试社团"), "申请流程测试", leaderId), adminId);
        clubService.create(new ClubAddDTO(uniqueName("其他社团"), "用于获得负责人角色", outsiderLeaderId), adminId);
    }

    @Test
    void duplicatePendingApplicationIsRejected() {
        applicationService.apply(clubId, studentId, "希望参加活动");

        assertThatThrownBy(() -> applicationService.apply(clubId, studentId, "再次申请"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已经存在待审核的入社申请");
    }

    @Test
    void onlyTheClubLeaderCanApproveAndApprovalCreatesMembership() {
        long applicationId = applicationService.apply(clubId, studentId, "希望加入社团");

        assertThatThrownBy(() -> applicationService.decide(
                applicationId, outsiderLeaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能管理自己负责的社团");

        applicationService.decide(applicationId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

        ClubMember member = clubMemberMapper.selectOne(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getUserId, studentId));
        assertThat(member).isNotNull();
        assertThat(member.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void rejectionRequiresReason() {
        long applicationId = applicationService.apply(clubId, studentId, "希望加入社团");

        assertThatThrownBy(() -> applicationService.decide(
                applicationId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, " ")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("驳回申请时必须填写理由");
    }

    @Test
    void rejectedStudentCanReapplyWithANewHistoryRecord() {
        long firstId = applicationService.apply(clubId, studentId, "第一次申请");
        applicationService.decide(firstId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "信息不完整"));

        long secondId = applicationService.apply(clubId, studentId, "补充信息后再次申请");

        assertThat(secondId).isNotEqualTo(firstId);
        Long rowCount = joinApplicationMapper.selectCount(Wrappers.<JoinApplication>lambdaQuery()
                .eq(JoinApplication::getUserId, studentId)
                .eq(JoinApplication::getClubId, clubId));
        assertThat(rowCount).isEqualTo(2);
    }

    @Test
    void processedApplicationCannotBeDecidedAgain() {
        long applicationId = applicationService.apply(clubId, studentId, "申请加入");
        applicationService.decide(applicationId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "暂不通过"));

        assertThatThrownBy(() -> applicationService.decide(
                applicationId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该申请已经处理");
    }

    @Test
    void historyPaginationPreservesTotalsAndRestrictsLeaderScope() {
        long first = applicationService.apply(clubId, studentId, "first");
        applicationService.decide(first, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "retry"));
        long second = applicationService.apply(clubId, studentId, "second");
        var page = applicationService.listForUser(studentId, new PageQuery(1, 1));
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.records()).extracting("id").containsExactly(second);
        var empty = applicationService.listForLeader(leaderId, new PageQuery(3, 1), "ALL");
        assertThat(empty.total()).isEqualTo(2);
        assertThat(empty.records()).isEmpty();
        assertThat(applicationService.listForLeader(outsiderLeaderId, new PageQuery(1, 10), "ALL").records()).isEmpty();
    }

    private String uniqueNo(String prefix) {
        return prefix + System.nanoTime();
    }

    private String uniqueName(String prefix) {
        return prefix + System.nanoTime();
    }
}
