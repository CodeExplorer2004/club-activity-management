package edu.fjut.clubactivity.user.controller;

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
class AdminUserControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void adminCanSearchRegisteredUsers() throws Exception {
        register("2026550001", "候选负责人");
        String adminToken = login("admin", "admin123");

        mockMvc.perform(get("/api/admin/users")
                        .param("keyword", "550001")
                        .header("satoken", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(1))
                .andExpect(jsonPath("$.data.records[0].studentNo").value("2026550001"))
                .andExpect(jsonPath("$.data.records[0].roles[0]").value("STUDENT"));
    }

    @Test
    void studentCannotSearchUsers() throws Exception {
        register("2026550002", "普通学生");
        String studentToken = login("2026550002", "Password123");

        mockMvc.perform(get("/api/admin/users").header("satoken", studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void candidateEndpointIsPagedAndRestrictedToAdmin() throws Exception {
        register("2026550003", "candidate");
        String adminToken = login("admin", "admin123");
        mockMvc.perform(get("/api/admin/users/leader-candidates")
                        .param("keyword", "550003").param("size", "1")
                        .header("satoken", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.records[0].studentNo").value("2026550003"));
        String studentToken = login("2026550003", "Password123");
        mockMvc.perform(get("/api/admin/users/leader-candidates").header("satoken", studentToken))
                .andExpect(status().isForbidden());
    }

    private void register(String studentNo, String realName) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterPayload(studentNo, realName, "Password123"))))
                .andExpect(status().isOk());
    }

    private String login(String studentNo, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginPayload(studentNo, password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return json.path("data").path("tokenValue").asText();
    }

    private record RegisterPayload(String studentNo, String realName, String password) {
    }

    private record LoginPayload(String studentNo, String password) {
    }
}
