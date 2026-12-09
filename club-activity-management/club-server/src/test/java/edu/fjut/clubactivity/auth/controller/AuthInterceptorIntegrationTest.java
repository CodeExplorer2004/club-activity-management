package edu.fjut.clubactivity.auth.controller;

import cn.dev33.satoken.exception.NotLoginException;
import edu.fjut.clubactivity.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(AuthInterceptorIntegrationTest.Fixture.class)
class AuthInterceptorIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @Test
    void newControllerWithoutExplicitChecksRequiresLoginAndAdviceReturnsJson() throws Exception {
        var result = mvc.perform(get("/api/auth-boundary-test/protected"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("登录状态已失效，请重新登录"))
                .andReturn();
        assertThat(result.getResolvedException()).isInstanceOf(NotLoginException.class);
        assertThat(result.getResponse().getForwardedUrl()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"GET,/api/clubs/export", "GET,/api/auth/login", "GET,/api/auth/register",
            "POST,/api/clubs", "POST,/api/activities"})
    void publicWhitelistOnlyAllowsDeclaredMethodAndRoute(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void anonymousPublicBrowseIncludesHeadAndMissingPublicRecordsRemain404() throws Exception {
        for (String path : new String[]{"/api/clubs", "/api/activities"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
            mvc.perform(head(path)).andExpect(status().isOk());
            mvc.perform(get(path + "/9223372036854775807"))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
        }
    }

    @Test
    void unknownRouteIs404EvenWithInvalidToken() throws Exception {
        mvc.perform(get("/api/auth-boundary-test/unknown"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
        mvc.perform(get("/api/auth-boundary-test/unknown").header("satoken", "invalid-token"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void invalidTokenCannotAccessNewController() throws Exception {
        mvc.perform(get("/api/auth-boundary-test/protected").header("satoken", "invalid-token"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void validSessionCanAccessControllerWithoutRoleRequirement() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"2026990101\",\"realName\":\"登录边界\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk());
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"2026990101\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(login).path("data").path("tokenValue").asText();
        mvc.perform(get("/api/auth-boundary-test/protected").header("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }

    @TestConfiguration
    static class Fixture {
        @Bean ProbeController authBoundaryProbeController() { return new ProbeController(); }
    }

    /** 测试专用端点故意不调用 StpUtil，验证默认保护来自真实拦截器。 */
    @TestComponent
    @RestController
    static class ProbeController {
        @GetMapping({"/api/auth-boundary-test/protected", "/api/clubs/export", "/api/auth/login", "/api/auth/register"})
        public Result<Void> read() { return Result.success(); }

        @PostMapping({"/api/clubs", "/api/activities"})
        public Result<Void> write() { return Result.success(); }
    }
}
