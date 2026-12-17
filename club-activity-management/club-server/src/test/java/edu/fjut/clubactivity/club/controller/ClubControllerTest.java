package edu.fjut.clubactivity.club.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClubControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    void studentCannotCallAdminCreateClubEndpoint() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"2026110101","realName":"普通学生","password":"Password123"}
                                """))
                .andExpect(status().isOk());
        String token = loginAndGetToken("2026110101", "Password123");

        mockMvc.perform(post("/api/admin/clubs")
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"越权创建的社团","description":"不应创建成功","leaderUserId":1}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void publicClubListHidesLeaderIdentityWhileAdminListShowsIt() throws Exception {
        long leaderId = registerAndGetUserId("2026110102", "隐私边界负责人");
        String adminToken = loginAndGetToken("admin", "admin123");
        mockMvc.perform(post("/api/admin/clubs")
                        .header("satoken", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateClubPayload("隐私边界社团", "验证公开响应", leaderId))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/clubs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].leaderStudentNo").doesNotExist())
                .andExpect(jsonPath("$.data.records[0].leaderName").doesNotExist());

        mockMvc.perform(get("/api/admin/clubs").header("satoken", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].leaderStudentNo").value("2026110102"))
                .andExpect(jsonPath("$.data.records[0].leaderName").value("隐私边界负责人"));
    }

    @Test
    void leaderCanQueryOwnClubsWithPaginationAndKeyword() throws Exception {
        long leaderId = registerAndGetUserId("2026110103", "page leader");
        String adminToken = loginAndGetToken("admin", "admin123");
        mockMvc.perform(post("/api/admin/clubs").header("satoken", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateClubPayload("page club", "description", leaderId))))
                .andExpect(status().isOk());
        String leaderToken = loginAndGetToken("2026110103", "Password123");
        mockMvc.perform(get("/api/leader/clubs").header("satoken", leaderToken)
                        .param("keyword", "page").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].name").value("page club"));
    }

    @Test
    void adminCanEditClubWithoutChangingLeaderAndCannotDuplicateName() throws Exception {
        long leader = registerAndGetUserId("2026120931", "编辑负责人");
        long other = registerAndGetUserId("2026120932", "其他学生");
        String admin = loginAndGetToken("admin", "admin123");
        long club = createClub(admin, "编辑前社团", leader);
        createClub(admin, "重复名称社团", leader);
        mockMvc.perform(put("/api/admin/clubs/" + club).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  编辑后社团  \",\"description\":\"新简介\",\"leaderUserId\":" + other + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/clubs/" + club)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("编辑后社团"))
                .andExpect(jsonPath("$.data.description").value("新简介"))
                .andExpect(jsonPath("$.data.leaderUserId").value(leader));
        mockMvc.perform(put("/api/admin/clubs/" + club).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"重复名称社团\",\"description\":\"简介\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/clubs/" + club)).andExpect(jsonPath("$.data.name").value("编辑后社团"));
    }

    @Test
    void clubEditingEnforcesRoleResourceAndInputBoundaries() throws Exception {
        registerAndGetUserId("2026120933", "学生");
        String body = "{\"name\":\"社团\",\"description\":\"简介\"}";
        mockMvc.perform(put("/api/admin/clubs/1").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/admin/clubs/1").header("satoken", loginAndGetToken("2026120933", "Password123"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        String admin = loginAndGetToken("admin", "admin123");
        mockMvc.perform(put("/api/admin/clubs/999999").header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/admin/clubs/0").header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/admin/clubs/1").header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" \",\"description\":\"简介\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void transferRemovesFormerLeaderOnlyFromThisClubAndRetainsOtherLeadership() throws Exception {
        long former = registerAndGetUserId("2026120941", "原负责人");
        long next = registerAndGetUserId("2026120942", "新负责人");
        String admin = loginAndGetToken("admin", "admin123");
        long first = createClub(admin, "交接一社", former);
        long second = createClub(admin, "交接二社", former);
        String formerToken = loginAndGetToken("2026120941", "Password123");
        for (long club : java.util.List.of(first, second)) {
            mockMvc.perform(patch("/api/admin/clubs/" + club + "/leader").header("satoken", admin)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"leaderUserId\":" + next + "}"))
                    .andExpect(status().isOk());
            org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                    "select status from club_member where club_id=? and user_id=?", String.class, club, former)).isEqualTo("LEFT");
            mockMvc.perform(get("/api/leader/clubs/" + club + "/members").header("satoken", formerToken))
                    .andExpect(status().isForbidden());
            if (club == first) {
                mockMvc.perform(get("/api/leader/clubs/" + second + "/members").header("satoken", formerToken))
                        .andExpect(status().isOk());
            }
        }
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "select count(*) from sys_user_role ur join sys_role r on r.id=ur.role_id where ur.user_id=? and r.role_code='LEADER'",
                Long.class, former)).isZero();
        String nextToken = loginAndGetToken("2026120942", "Password123");
        mockMvc.perform(get("/api/me/clubs").header("satoken", nextToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2)).andExpect(jsonPath("$.data.records[0].memberRole").value("LEADER"));
        mockMvc.perform(get("/api/me/clubs").header("satoken", formerToken)).andExpect(jsonPath("$.data.total").value(0));
        String applyBody = mockMvc.perform(post("/api/clubs/" + first + "/join-applications").header("satoken", formerToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"重新以普通成员加入\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long application = objectMapper.readTree(applyBody).path("data").path("applicationId").asLong();
        mockMvc.perform(patch("/api/leader/join-applications/" + application).header("satoken", nextToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/me/clubs").header("satoken", formerToken)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].memberRole").value("MEMBER"));
    }

    @Test
    void transferValidatesAdminCandidateAndKeepsOriginalStateOnFailure() throws Exception {
        long leader = registerAndGetUserId("2026120943", "负责人");
        String admin = loginAndGetToken("admin", "admin123");
        long club = createClub(admin, "交接边界社团", leader);
        String path = "/api/admin/clubs/" + club + "/leader";
        String body = "{\"leaderUserId\":" + leader + "}";
        mockMvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        mockMvc.perform(patch(path).header("satoken", loginAndGetToken("2026120943", "Password123"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content("{\"leaderUserId\":999999}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content("{\"leaderUserId\":0}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/clubs/" + club)).andExpect(jsonPath("$.data.leaderUserId").value(leader));
    }

    @Test
    void incomingLeadersPendingApplicationIsProcessedSoLaterExitRequiresANewApplication() throws Exception {
        long firstLeader = registerAndGetUserId("2026120945", "首任负责人");
        long secondLeader = registerAndGetUserId("2026120946", "接任申请人");
        long thirdLeader = registerAndGetUserId("2026120947", "第三任负责人");
        String admin = loginAndGetToken("admin", "admin123");
        long club = createClub(admin, "交接申请衔接社团", firstLeader);
        String applicant = loginAndGetToken("2026120946", "Password123");
        String body = mockMvc.perform(post("/api/clubs/" + club + "/join-applications").header("satoken", applicant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"希望加入\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long original = objectMapper.readTree(body).path("data").path("applicationId").asLong();
        mockMvc.perform(patch("/api/admin/clubs/" + club + "/leader").header("satoken", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"leaderUserId\":" + secondLeader + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/me/join-applications").header("satoken", applicant))
                .andExpect(jsonPath("$.data.records[0].status").value("APPROVED"));
        mockMvc.perform(patch("/api/admin/clubs/" + club + "/leader").header("satoken", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"leaderUserId\":" + thirdLeader + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/leader/join-applications/" + original).header("satoken", loginAndGetToken("2026120947", "Password123"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/clubs/" + club + "/join-applications").header("satoken", applicant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"重新申请\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanDisableAndRestoreClubWithoutDeletingPendingWork() throws Exception {
        long leader = registerAndGetUserId("2026990012", "停办负责人");
        String admin = loginAndGetToken("admin", "admin123");
        long club = createClub(admin, "状态社团", leader);
        long applicant = registerAndGetUserId("2026990013", "待审学生");
        jdbc.update("insert into club_join_application(club_id,user_id,apply_reason,status) values(?,?,?,?)", club, applicant, "申请", "PENDING");
        String leaderToken = loginAndGetToken("2026990012", "Password123");
        String path = "/api/admin/clubs/" + club + "/status";
        mockMvc.perform(patch(path).header("satoken", leaderToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}")).andExpect(status().isForbidden());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}")).andExpect(status().isOk());
        mockMvc.perform(get("/api/clubs/" + club)).andExpect(status().isNotFound());
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("select count(*) from club_join_application where club_id=? and status='PENDING'", Integer.class, club)).isEqualTo(1);
        mockMvc.perform(post("/api/clubs/" + club + "/join-applications").header("satoken", leaderToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"申请\"}")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/leader/clubs").header("satoken", leaderToken).param("keyword", "状态社团"))
                .andExpect(jsonPath("$.data.total").value(0));
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DISABLED\"}")).andExpect(status().isOk());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACTIVE\"}")).andExpect(status().isOk());
        mockMvc.perform(get("/api/clubs/" + club)).andExpect(status().isOk());
        mockMvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"UNKNOWN\"}")).andExpect(status().isBadRequest());
    }

    private long createClub(String token, String name, long leader) throws Exception {
        String body = mockMvc.perform(post("/api/admin/clubs").header("satoken", token).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateClubPayload(name, "简介", leader))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("clubId").asLong();
    }

    private long registerAndGetUserId(String studentNo, String realName) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterPayload(studentNo, realName, "Password123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data").path("userId").asLong();
    }

    private String loginAndGetToken(String studentNo, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload(studentNo, password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return json.path("data").path("tokenValue").asText();
    }

    private record LoginPayload(String studentNo, String password) {
    }

    private record RegisterPayload(String studentNo, String realName, String password) {
    }

    private record CreateClubPayload(String name, String description, long leaderUserId) {
    }
}
