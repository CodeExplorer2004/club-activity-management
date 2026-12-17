package edu.fjut.clubactivity.activity.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AttendanceSearchTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private AttendanceService attendance;
    private long activity;
    private long first;
    private long second;

    @BeforeEach
    void prepareRegistrations() {
        activity = openActivity(10);
        first = registrations.register(activity, studentId);
        second = registrations.register(activity, otherStudentId);
        long cancelledStudent = authService.register(new UserRegisterDTO(unique("cancelled"), "参与学生丙", "Password123"));
        registrations.cancel(registrations.register(activity, cancelledStudent), cancelledStudent);
        registrations.register(openActivity(10), studentId);
        moveToInProgress(activity);
        attendance.checkIn(second, leaderId);
    }

    @Test
    void keywordMatchesStudentNumberOrNameWithinCurrentActivityAndBeforePagination() throws Exception {
        String token = token(leaderId);
        mvc.perform(get(path()).header("satoken", token).param("keyword", "  参与学生  ").param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(second))
                .andExpect(jsonPath("$.data.records[0].status").value("CHECKED_IN"));
        mvc.perform(get(path()).header("satoken", token).param("keyword", userMapper.selectById(studentId).getStudentNo()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(first));
        mvc.perform(get(path()).header("satoken", token).param("keyword", "学生甲"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(first));
        mvc.perform(get(path()).header("satoken", token).param("keyword", "参与学生").param("page", "99"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records").isEmpty());
        for (String keyword : java.util.List.of("参与学生丙", "无此学生", "' OR 1=1 --")) {
            mvc.perform(get(path()).header("satoken", token).param("keyword", keyword))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        }
        mvc.perform(get(path()).header("satoken", token).param("keyword", "   "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2));
        mvc.perform(get(path()).header("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    void searchingDoesNotBypassRoleOwnershipOrPageValidation() throws Exception {
        mvc.perform(get(path()).param("keyword", "参与学生")).andExpect(status().isUnauthorized());
        mvc.perform(get(path()).header("satoken", token(studentId)).param("keyword", "参与学生"))
                .andExpect(status().isForbidden());
        mvc.perform(get(path()).header("satoken", token(outsiderLeaderId)).param("keyword", "参与学生"))
                .andExpect(status().isForbidden());
        mvc.perform(get(path()).header("satoken", token(leaderId)).param("keyword", "参与学生").param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    private String path() { return "/api/leader/activities/" + activity + "/registrations"; }

    private String token(long userId) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", userMapper.selectById(userId).getStudentNo(), "password", "Password123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
