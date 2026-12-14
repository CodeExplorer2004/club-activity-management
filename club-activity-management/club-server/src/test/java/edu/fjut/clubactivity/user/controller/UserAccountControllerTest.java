package edu.fjut.clubactivity.user.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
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
class UserAccountControllerTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private AuthService auth;
    private String studentToken;

    @BeforeEach
    void prepare() throws Exception {
        auth.register(new UserRegisterDTO("2026120910", "原姓名", "Password123"));
        studentToken = token("2026120910", "Password123");
    }

    @Test
    void profileUpdatesOnlyOwnNameAndReturnsNoSecrets() throws Exception {
        mvc.perform(put("/api/me/profile").header("satoken", studentToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"realName\":\"  新姓名  \",\"studentNo\":\"admin\",\"roles\":[\"ADMIN\"],\"id\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.realName").value("新姓名"))
                .andExpect(jsonPath("$.data.studentNo").value("2026120910"))
                .andExpect(jsonPath("$.data.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
        mvc.perform(get("/api/auth/me").header("satoken", studentToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.realName").value("新姓名"));
    }

    @Test
    void profileRequiresLoginAndValidName() throws Exception {
        mvc.perform(put("/api/me/profile").contentType(MediaType.APPLICATION_JSON).content("{\"realName\":\"姓名\"}"))
                .andExpect(status().isUnauthorized());
        for (String name : java.util.List.of(" ", "名".repeat(65))) {
            mvc.perform(put("/api/me/profile").header("satoken", studentToken).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(java.util.Map.of("realName", name))))
                    .andExpect(status().isBadRequest());
        }
    }

    private String token(String studentNo, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", studentNo, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
