package edu.fjut.clubactivity.user.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountStatusTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @org.junit.jupiter.api.AfterEach
    void cleanup() {
        jdbc.update("delete from sys_user_role where user_id in (select id from sys_user where student_no = '2026990001')");
        jdbc.update("delete from sys_user where student_no = '2026990001'");
    }

    String login(String account, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", account, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }

    @Test
    void banInvalidatesExistingSessionsAndUnbanRequiresNewLogin() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentNo\":\"2026990001\",\"realName\":\"状态测试\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk());
        String token = login("2026990001", "Password123");
        String second = login("2026990001", "Password123");
        long id = json.readTree(mvc.perform(get("/api/auth/me").header("satoken", token))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        String admin = login("admin", "admin123");
        String path = "/api/admin/users/" + id + "/enabled";
        for (Object invalid : java.util.List.of(0, 2, "false")) {
            mvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(java.util.Map.of("enabled", invalid)))).andExpect(status().isBadRequest());
        }
        mvc.perform(patch(path).header("satoken", token).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk());
        for (String old : java.util.List.of(token, second)) {
            mvc.perform(get("/api/auth/me").header("satoken", old)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentNo\":\"2026990001\",\"password\":\"Password123\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(status().isOk());
        login("2026990001", "Password123");
        mvc.perform(get("/api/auth/me").header("satoken", token)).andExpect(status().isUnauthorized());
        long adminId = json.readTree(mvc.perform(get("/api/auth/me").header("satoken", admin))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        mvc.perform(patch("/api/admin/users/" + adminId + "/enabled").header("satoken", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}")).andExpect(status().isBadRequest());
        mvc.perform(patch(path).header("satoken", admin).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/admin/users/999999/enabled").header("satoken", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}")).andExpect(status().isNotFound());
    }
}
