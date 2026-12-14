package edu.fjut.clubactivity.user.controller;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.user.entity.UserRole;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordChangeControllerTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private AuthService auth;
    @Autowired private UserMapper users;
    @Autowired private UserRoleMapper roles;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    private org.springframework.security.crypto.password.PasswordEncoder encoder;
    private long userId;
    private String firstToken;

    @BeforeEach
    void prepare() throws Exception {
        userId = auth.register(new UserRegisterDTO("2026120920", "改密测试", "Password123"));
        firstToken = login("Password123");
    }
    @AfterEach
    void cleanup() {
        cn.dev33.satoken.stp.StpUtil.logout(userId);
        roles.delete(Wrappers.<UserRole>lambdaQuery().eq(UserRole::getUserId, userId));
        users.deleteById(userId);
    }
    @Test
    void changeRequiresOldPasswordAndInvalidatesEverySessionAfterCommit() throws Exception {
        String secondToken = login("Password123");
        mvc.perform(put("/api/me/password").header("satoken", firstToken).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("oldPassword", "wrong", "newPassword", "Changed123"))))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/auth/me").header("satoken", secondToken)).andExpect(status().isOk());
        mvc.perform(put("/api/me/password").header("satoken", firstToken).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("oldPassword", "Password123", "newPassword", "Changed123"))))
                .andExpect(status().isOk());
        for (String token : java.util.List.of(firstToken, secondToken)) {
            mvc.perform(get("/api/auth/me").header("satoken", token)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentNo\":\"2026120920\",\"password\":\"Password123\"}"))
                .andExpect(status().isBadRequest());
        login("Changed123");
    }
    @Test
    void invalidPasswordsAreRejectedWithoutChangingCredentials() throws Exception {
        for (String password : java.util.List.of("short", "12345678", "Password123", "a1" + "中".repeat(25))) {
            mvc.perform(put("/api/me/password").header("satoken", firstToken).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of("oldPassword", "Password123", "newPassword", password))))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(put("/api/me/password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"oldPassword\":\"Password123\",\"newPassword\":\"Changed123\"}"))
                .andExpect(status().isUnauthorized());
        login("Password123");
    }
    @Test
    void loginAlreadyCheckingTheOldPasswordCannotSurvivePasswordChange() throws Exception {
        var checked = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.doAnswer(invocation -> {
            boolean matches = (boolean) invocation.callRealMethod();
            if (Thread.currentThread().getName().equals("race-old-password") && matches) {
                checked.countDown();
                if (!release.await(10, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("release timeout");
            }
            return matches;
        }).when(encoder).matches(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var oldLogin = pool.submit(() -> { Thread.currentThread().setName("race-old-password"); return login("Password123"); });
            org.assertj.core.api.Assertions.assertThat(checked.await(10, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            var change = pool.submit(() -> {
                mvc.perform(put("/api/me/password").header("satoken", firstToken).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("oldPassword", "Password123", "newPassword", "Changed123"))))
                        .andExpect(status().isOk());
                return true;
            });
            try { change.get(1, java.util.concurrent.TimeUnit.SECONDS); }
            catch (java.util.concurrent.TimeoutException waitingForLoginLock) { /* 改密等待持锁登录完成。 */ }
            finally { release.countDown(); }
            String oldToken = oldLogin.get(10, java.util.concurrent.TimeUnit.SECONDS);
            change.get(10, java.util.concurrent.TimeUnit.SECONDS);
            mvc.perform(get("/api/auth/me").header("satoken", oldToken)).andExpect(status().isUnauthorized());
        } finally { release.countDown(); }
    }

    private String login(String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("studentNo", "2026120920", "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
