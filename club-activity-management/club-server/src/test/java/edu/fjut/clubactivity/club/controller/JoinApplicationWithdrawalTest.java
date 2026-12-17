package edu.fjut.clubactivity.club.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.entity.JoinApplication;
import edu.fjut.clubactivity.club.entity.ClubMember;
import edu.fjut.clubactivity.club.mapper.JoinApplicationMapper;
import edu.fjut.clubactivity.club.mapper.ClubMemberMapper;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class JoinApplicationWithdrawalTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private AuthService auth;
    @Autowired private ClubService clubs;
    @Autowired private JoinApplicationService applications;
    @Autowired private JoinApplicationMapper records;
    @Autowired private ClubMemberMapper members;
    @Autowired private UserMapper users;
    @Autowired private JdbcTemplate jdbc;
    private long leader;
    private long student;
    private long outsider;
    private long club;
    private boolean committedFixtures;

    @BeforeEach
    void prepare() {
        long admin = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        leader = auth.register(new UserRegisterDTO("withdrawLeader", "负责人", "Password123"));
        student = auth.register(new UserRegisterDTO("withdrawStudent", "申请人", "Password123"));
        outsider = auth.register(new UserRegisterDTO("withdrawOther", "其他学生", "Password123"));
        club = clubs.create(new ClubAddDTO("撤回测试社团", "说明", leader), admin);
    }

    @Test
    void pendingOwnerCanWithdrawAndReapplyWithoutReusingHistoryOrCreatingMembership() throws Exception {
        long first = applications.apply(club, student, "首次申请");
        String token = token("withdrawStudent", "Password123");
        mvc.perform(patch(path(first)).header("satoken", token)).andExpect(status().isOk());
        JoinApplication old = records.selectById(first);
        assertThat(old.getStatus()).isEqualTo("WITHDRAWN");
        assertThat(old.getReviewedBy()).isNull();
        assertThat(old.getReviewedAt()).isNull();
        assertThat(members.selectCount(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, club).eq(ClubMember::getUserId, student))).isZero();
        mvc.perform(get("/api/me/join-applications").header("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records[0].status").value("WITHDRAWN"));
        long second = applications.apply(club, student, "重新申请");
        assertThat(second).isNotEqualTo(first);
        assertThatThrownBy(() -> applications.decide(first, leader, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null)))
                .isInstanceOf(BusinessException.class).hasMessage("该申请已经处理");
        assertThat(records.selectById(second).getStatus()).isEqualTo("PENDING");
        mvc.perform(patch(path(first)).header("satoken", token)).andExpect(status().isBadRequest());
    }

    @Test
    void processedOrForeignApplicationsCannotBeWithdrawnAndRolesAreChecked() throws Exception {
        long pending = applications.apply(club, student, "申请");
        mvc.perform(patch(path(pending))).andExpect(status().isUnauthorized());
        mvc.perform(patch(path(pending)).header("satoken", token("admin", "admin123")))
                .andExpect(status().isForbidden());
        mvc.perform(patch(path(pending)).header("satoken", token("withdrawOther", "Password123")))
                .andExpect(status().isForbidden());
        assertThat(records.selectById(pending).getStatus()).isEqualTo("PENDING");
        String token = token("withdrawStudent", "Password123");
        applications.decide(pending, leader, new JoinApplicationAuditDTO(AuditDecision.REJECT, "补充信息"));
        mvc.perform(patch(path(pending)).header("satoken", token)).andExpect(status().isBadRequest());
        long approved = applications.apply(club, student, "补充信息后申请");
        applications.decide(approved, leader, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        mvc.perform(patch(path(approved)).header("satoken", token)).andExpect(status().isBadRequest());
        mvc.perform(patch(path(0)).header("satoken", token)).andExpect(status().isBadRequest());
        mvc.perform(patch(path(Long.MAX_VALUE)).header("satoken", token)).andExpect(status().isNotFound());
    }

    /** 不使用测试外层事务，让两个真实请求各自提交，验证竞争结果与成员关系一致。 */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentApprovalAndWithdrawalOnlyOneSucceeds() throws Exception {
        committedFixtures = true;
        long application = applications.apply(club, student, "并发申请");
        String studentToken = token("withdrawStudent", "Password123");
        String leaderToken = token("withdrawLeader", "Password123");
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var withdraw = pool.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
                return mvc.perform(patch(path(application)).header("satoken", studentToken))
                        .andReturn().getResponse().getStatus();
            });
            var approve = pool.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
                return mvc.perform(patch("/api/leader/join-applications/" + application).header("satoken", leaderToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                        .andReturn().getResponse().getStatus();
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(java.util.List.of(withdraw.get(15, TimeUnit.SECONDS), approve.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 400);
        }
        String result = records.selectById(application).getStatus();
        assertThat(result).isIn("WITHDRAWN", "APPROVED");
        assertThat(members.selectCount(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, club).eq(ClubMember::getUserId, student)))
                .isEqualTo("APPROVED".equals(result) ? 1L : 0L);
    }

    @AfterEach
    void removeCommittedFixtures() {
        if (!committedFixtures) return;
        jdbc.update("delete from club_join_application where club_id = ?", club);
        jdbc.update("delete from club_member where club_id = ?", club);
        jdbc.update("delete from club_info where id = ?", club);
        jdbc.update("delete from sys_user_role where user_id in (?, ?, ?)", leader, student, outsider);
        jdbc.update("delete from sys_user where id in (?, ?, ?)", leader, student, outsider);
    }

    private String path(long id) { return "/api/me/join-applications/" + id + "/withdraw"; }

    private String token(String account, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", account, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
