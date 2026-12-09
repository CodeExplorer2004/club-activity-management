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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClubControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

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
