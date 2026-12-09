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
