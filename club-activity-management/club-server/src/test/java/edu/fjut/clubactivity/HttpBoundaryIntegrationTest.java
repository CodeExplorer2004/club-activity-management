package edu.fjut.clubactivity;

import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HttpBoundaryIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserMapper users;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void invalidPathTypeIsBadRequest() throws Exception {
        mvc.perform(get("/api/activities/not-a-number"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
    }

    @ParameterizedTest
    @CsvSource({"page,0", "page,-1", "size,0", "size,101", "page,abc", "size,abc", "page,2147483648"})
    void invalidPaginationIsBadRequest(String parameter, String value) throws Exception {
        for (String endpoint : new String[]{"/api/activities", "/api/clubs"}) {
            mvc.perform(get(endpoint).param(parameter, value))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        }
    }

    @Test
    void unsupportedMethodRetainsMethodNotAllowed() throws Exception {
        mvc.perform(delete("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.code").value(405));
    }

    @Test
    void unknownRouteRetainsNotFound() throws Exception {
        mvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void unsupportedMediaTypeRetains415() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("password=secret"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value(415));
    }

    @Test
    void disabledAccountCannotUseExistingSessionOnProtectedEndpoints() throws Exception {
        Session session = registerAndLogin("2026990001");
        User user = users.selectById(session.userId());
        user.setEnabled(false);
        users.updateById(user);
        mvc.perform(get("/api/me/registrations").header("satoken", session.token()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mvc.perform(get("/api/auth/me").header("satoken", session.token()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout").header("satoken", session.token()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/activities/1/registrations").header("satoken", session.token()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/activities").header("satoken", session.token()))
                .andExpect(status().isOk());
    }

    @Test
    void deletedAccountCannotUseExistingSession() throws Exception {
        Session session = registerAndLogin("2026990002");
        jdbc.update("delete from sys_user_role where user_id = ?", session.userId());
        users.deleteById(session.userId());
        mvc.perform(get("/api/me/registrations").header("satoken", session.token()))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    }

    private Session registerAndLogin(String studentNo) throws Exception {
        String registration = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"" + studentNo + "\",\"realName\":\"边界测试\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"" + studentNo + "\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Session(json.readTree(registration).path("data").path("userId").asLong(),
                json.readTree(login).path("data").path("tokenValue").asText());
    }

    private record Session(long userId, String token) { }
}
