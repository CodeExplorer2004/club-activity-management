package edu.fjut.clubactivity.club.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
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
class ClubLogoTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    String login(String account, String password) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", account, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("tokenValue").asText();
    }
    @Test
    void leaderOwnsLogoAndPublicReadsUseTheStoredImage() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentNo\":\"2026990020\",\"realName\":\"图片负责人\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk());
        String leader = login("2026990020", "Password123");
        long userId = json.readTree(mvc.perform(get("/api/auth/me").header("satoken", leader))
                .andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        String admin = login("admin", "admin123");
        long club = json.readTree(mvc.perform(post("/api/admin/clubs").header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("name", "Logo社团", "description", "测试", "leaderUserId", userId))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("clubId").asLong();
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aN1cAAAAASUVORK5CYII=");
        String path = "/api/leader/clubs/" + club + "/logo";
        mvc.perform(multipart(path).file(new MockMultipartFile("file", "logo.png", "image/png", png)).header("satoken", admin))
                .andExpect(status().isForbidden());
        for (String invalid : java.util.List.of("../test.png", "png")) {
            mvc.perform(multipart(path).file(new MockMultipartFile("file", invalid, "image/png", png))
                    .header("satoken", leader)).andExpect(status().isBadRequest());
        }
        String url = json.readTree(mvc.perform(multipart(path).file(new MockMultipartFile("file", "logo.png", "image/png", png))
                .header("satoken", leader)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .path("data").path("logoUrl").asText();
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(png));
        mvc.perform(get("/api/clubs/" + club)).andExpect(jsonPath("$.data.logoUrl").value(url));
        mvc.perform(multipart(path).file(new MockMultipartFile("file", "fake.png", "image/png", "invalid".getBytes()))
                .header("satoken", leader)).andExpect(status().isBadRequest());
        mvc.perform(multipart(path).file(new MockMultipartFile("file", "big.png", "image/png", new byte[2097153]))
                .header("satoken", leader)).andExpect(status().isBadRequest());
        mvc.perform(delete(path).header("satoken", leader)).andExpect(status().isOk());
        mvc.perform(get("/api/clubs/" + club)).andExpect(jsonPath("$.data.logoUrl").doesNotExist());
        mvc.perform(patch("/api/admin/clubs/" + club + "/status").header("satoken", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DISABLED\"}")).andExpect(status().isOk());
        mvc.perform(multipart(path).file(new MockMultipartFile("file", "logo.png", "image/png", png)).header("satoken", leader))
                .andExpect(status().isNotFound());
    }
}
