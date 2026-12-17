package edu.fjut.clubactivity.club.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClubMembershipControllerTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private AuthService auth;
    @Autowired private ClubService clubs;
    @Autowired private JoinApplicationService applications;
    @Autowired private ClubMapper clubMapper;
    @Autowired private UserMapper users;
    private long leaderId;
    private long studentId;
    private long firstClub;
    private long secondClub;

    @BeforeEach
    void prepare() {
        long adminId = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        leaderId = auth.register(new UserRegisterDTO("2026120901", "负责人", "Password123"));
        studentId = auth.register(new UserRegisterDTO("2026120902", "成员", "Password123"));
        firstClub = clubs.create(new ClubAddDTO("成员查询一社", "阅读", leaderId), adminId);
        secondClub = clubs.create(new ClubAddDTO("成员查询二社", "摄影", leaderId), adminId);
    }

    @Test
    void leaderApplicationsDefaultToPendingAndFilterBeforePagingWithoutLeakingOtherClubs() throws Exception {
        long rejected = applications.apply(firstClub, studentId, "首次申请");
        applications.decide(rejected, leaderId, new JoinApplicationAuditDTO(AuditDecision.REJECT, "补充信息"));
        long withdrawn = applications.apply(firstClub, studentId, "再次申请");
        applications.withdraw(withdrawn, studentId);
        long approved = applications.apply(firstClub, studentId, "完整申请");
        applications.decide(approved, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        long nextStudent = auth.register(new UserRegisterDTO("queryStudent", "待审学生", "Password123"));
        long firstPending = applications.apply(firstClub, nextStudent, "待审一");
        long secondPending = applications.apply(secondClub, nextStudent, "待审二");
        long otherLeader = auth.register(new UserRegisterDTO("queryOtherLeader", "其他负责人", "Password123"));
        long admin = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        long otherClub = clubs.create(new ClubAddDTO("其他查询社团", "隔离", otherLeader), admin);
        applications.apply(otherClub, nextStudent, "其他社团待审");
        String path = "/api/leader/join-applications";
        String token = token("2026120901", "Password123");
        mvc.perform(get(path).header("satoken", token).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(secondPending));
        mvc.perform(get(path).header("satoken", token).param("status", "PENDING").param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(firstPending));
        mvc.perform(get(path).header("satoken", token).param("status", "ALL").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(5));
        for (String filter : java.util.List.of("APPROVED", "REJECTED", "WITHDRAWN")) {
            mvc.perform(get(path).header("satoken", token).param("status", filter))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].status").value(filter));
        }
        mvc.perform(get(path).header("satoken", token).param("status", "PENDING").param("page", "99"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records").isEmpty());
        mvc.perform(get(path).header("satoken", token).param("status", "unknown"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("satoken", token("2026120902", "Password123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyApprovedMembershipAppearsAndCannotChooseAnotherUser() throws Exception {
        long application = applications.apply(firstClub, studentId, "加入阅读");
        String token = token("2026120902", "Password123");
        mvc.perform(get("/api/me/clubs").header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.REJECT, "补充资料"));
        mvc.perform(get("/api/me/clubs").header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        application = applications.apply(firstClub, studentId, "补充后申请");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        mvc.perform(get("/api/me/clubs").header("satoken", token).param("userId", String.valueOf(leaderId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].clubId").value(firstClub))
                .andExpect(jsonPath("$.data.records[0].name").value("成员查询一社"))
                .andExpect(jsonPath("$.data.records[0].memberRole").value("MEMBER"))
                .andExpect(jsonPath("$.data.records[0].joinedAt").exists());
    }

    @Test
    void leaderIsAlsoMemberAndFilteringPrecedesPaging() throws Exception {
        String token = token("2026120901", "Password123");
        mvc.perform(get("/api/me/clubs").header("satoken", token).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].clubId").value(secondClub))
                .andExpect(jsonPath("$.data.records[0].memberRole").value("LEADER"));
        clubMapper.update(null, Wrappers.<Club>lambdaUpdate().eq(Club::getId, secondClub).set(Club::getStatus, "INACTIVE"));
        mvc.perform(get("/api/me/clubs").header("satoken", token).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].clubId").value(firstClub));
        mvc.perform(get("/api/me/clubs").header("satoken", token).param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records").isEmpty());
    }

    @Test
    void authenticationRoleAndPageBoundariesAreEnforced() throws Exception {
        mvc.perform(get("/api/me/clubs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/clubs").header("satoken", token("admin", "admin123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/me/clubs").header("satoken", token("2026120902", "Password123")).param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leaderSeesOnlySelectedClubMembersIncludingLeaderAndDisabledUsers() throws Exception {
        long application = applications.apply(firstClub, studentId, "阅读");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, studentId).set(User::getEnabled, false));
        String token = token("2026120901", "Password123");
        mvc.perform(get("/api/leader/clubs/" + firstClub + "/members").header("satoken", token).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].userId").value(studentId))
                .andExpect(jsonPath("$.data.records[0].studentNo").value("2026120902"))
                .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/leader/clubs/" + firstClub + "/members").header("satoken", token).param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records[0].memberRole").value("LEADER"));
        mvc.perform(get("/api/leader/clubs/" + secondClub + "/members").header("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get("/api/leader/clubs/" + firstClub + "/members").header("satoken", token).param("page", "99"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records").isEmpty());
    }

    @Test
    void membersRequireLeaderRoleAndOwnershipOfAnActiveClub() throws Exception {
        String path = "/api/leader/clubs/" + firstClub + "/members";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("satoken", token("2026120902", "Password123"))).andExpect(status().isForbidden());
        mvc.perform(get(path).header("satoken", token("admin", "admin123"))).andExpect(status().isForbidden());
        long outsider = auth.register(new UserRegisterDTO("2026120903", "其他负责人", "Password123"));
        long admin = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        clubs.create(new ClubAddDTO("外部社团", "范围测试", outsider), admin);
        mvc.perform(get(path).header("satoken", token("2026120903", "Password123"))).andExpect(status().isForbidden());
        String token = token("2026120901", "Password123");
        mvc.perform(get("/api/leader/clubs/0/members").header("satoken", token)).andExpect(status().isBadRequest());
        clubMapper.update(null, Wrappers.<Club>lambdaUpdate().eq(Club::getId, firstClub).set(Club::getStatus, "INACTIVE"));
        mvc.perform(get(path).header("satoken", token)).andExpect(status().isNotFound());
    }

    @Test
    void memberCanLeaveAndReapplyButLeaderMustTransferFirst() throws Exception {
        long application = applications.apply(firstClub, studentId, "加入");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        String token = token("2026120902", "Password123");
        String path = "/api/me/clubs/" + firstClub + "/membership";
        mvc.perform(delete(path).header("satoken", token)).andExpect(status().isOk());
        mvc.perform(get("/api/me/clubs").header("satoken", token)).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(delete(path).header("satoken", token)).andExpect(status().isBadRequest());
        application = applications.apply(firstClub, studentId, "重新加入");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        mvc.perform(get("/api/me/clubs").header("satoken", token)).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].memberRole").value("MEMBER"));
        mvc.perform(delete(path).header("satoken", token("2026120901", "Password123"))).andExpect(status().isBadRequest());
    }

    @Test
    void leavingRequiresStudentAndCannotRemoveAnotherUsersMembership() throws Exception {
        String path = "/api/me/clubs/" + firstClub + "/membership";
        mvc.perform(delete(path)).andExpect(status().isUnauthorized());
        mvc.perform(delete(path).header("satoken", token("admin", "admin123"))).andExpect(status().isForbidden());
        mvc.perform(delete(path).header("satoken", token("2026120902", "Password123")).param("userId", String.valueOf(leaderId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leaderCanRemoveOrdinaryMemberOnlyFromOwnClubAndStudentMayReapply() throws Exception {
        long application = applications.apply(firstClub, studentId, "加入");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        String leaderToken = token("2026120901", "Password123");
        mvc.perform(delete("/api/leader/clubs/" + secondClub + "/members/" + studentId).header("satoken", leaderToken))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/leader/clubs/" + firstClub + "/members/" + leaderId).header("satoken", leaderToken))
                .andExpect(status().isBadRequest());
        String path = "/api/leader/clubs/" + firstClub + "/members/" + studentId;
        mvc.perform(delete(path).header("satoken", leaderToken)).andExpect(status().isOk());
        mvc.perform(delete(path).header("satoken", leaderToken)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/me/clubs").header("satoken", token("2026120902", "Password123")))
                .andExpect(jsonPath("$.data.total").value(0));
        org.assertj.core.api.Assertions.assertThat(applications.apply(firstClub, studentId, "重新申请")).isPositive();
    }

    @Test
    void memberRemovalRejectsAnonymousStudentAdminAndOtherLeader() throws Exception {
        String path = "/api/leader/clubs/" + firstClub + "/members/" + studentId;
        mvc.perform(delete(path)).andExpect(status().isUnauthorized());
        mvc.perform(delete(path).header("satoken", token("2026120902", "Password123"))).andExpect(status().isForbidden());
        mvc.perform(delete(path).header("satoken", token("admin", "admin123"))).andExpect(status().isForbidden());
        long outsider = auth.register(new UserRegisterDTO("2026120904", "外部负责人", "Password123"));
        long admin = users.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        clubs.create(new ClubAddDTO("移除边界外社团", "范围", outsider), admin);
        mvc.perform(delete(path).header("satoken", token("2026120904", "Password123"))).andExpect(status().isForbidden());
    }

    private String token(String studentNo, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", studentNo, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
