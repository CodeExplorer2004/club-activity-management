package edu.fjut.clubactivity.user.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties = "club.upload.image-dir=target/test-images")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AvatarTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    String login(String account, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("studentNo", account, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("tokenValue").asText();
    }
    @Test
    void avatarBelongsToCurrentUserAndSurvivesProfileUpdate() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("studentNo", "2026990030", "realName", "头像用户", "password", "Password123"))))
                .andExpect(status().isOk());
        String user = login("2026990030", "Password123");
        String admin = login("admin", "admin123");
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aN1cAAAAASUVORK5CYII=");
        mvc.perform(multipart("/api/me/avatar").file(new MockMultipartFile("wrong", "test.png", "image/png", png))
                .header("satoken", user)).andExpect(status().isBadRequest());
        String url = json.readTree(mvc.perform(multipart("/api/me/avatar")
                .file(new MockMultipartFile("file", "test.png", "image/png", png)).param("userId", "1").header("satoken", user))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("avatarUrl").asText();
        mvc.perform(get("/api/auth/me").header("satoken", user)).andExpect(jsonPath("$.data.avatarUrl").value(url));
        mvc.perform(get("/api/auth/me").header("satoken", admin)).andExpect(jsonPath("$.data.avatarUrl").doesNotExist());
        mvc.perform(put("/api/me/profile").header("satoken", user).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("realName", "新名字"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.avatarUrl").value(url));
        mvc.perform(get("/api/admin/users").param("keyword", "2026990030").header("satoken", admin))
                .andExpect(jsonPath("$.data.records[0].avatarUrl").value(url));
        mvc.perform(delete("/api/me/avatar").header("satoken", user)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("satoken", user)).andExpect(jsonPath("$.data.avatarUrl").doesNotExist());
        mvc.perform(multipart("/api/me/avatar").file(new MockMultipartFile("file", "test.png", "image/png", png)))
                .andExpect(status().isUnauthorized());
    }
}
