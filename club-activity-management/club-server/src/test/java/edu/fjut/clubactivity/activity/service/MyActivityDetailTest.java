package edu.fjut.clubactivity.activity.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MyActivityDetailTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private AttendanceService attendance;
    @Autowired private ObjectMapper json;

    @Test
    void ownHistoryIncludesFullActivityAndCurrentRegistrationEvenAfterCancellation() throws Exception {
        long activity = openActivity(10);
        long registration = registrations.register(activity, studentId);
        String token = token(studentId);
        String path = "/api/me/activities/" + activity;
        mvc.perform(get(path).header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activity.id").value(activity))
                .andExpect(jsonPath("$.data.activity.description").value("活动闭环测试"))
                .andExpect(jsonPath("$.data.activity.location").value("报告厅"))
                .andExpect(jsonPath("$.data.activity.signupStartAt").exists())
                .andExpect(jsonPath("$.data.registrationStatus").value("REGISTERED"));
        registrations.cancel(registration, studentId);
        mvc.perform(get(path).header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.registrationStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.data.cancelledAt").exists());
        activityService.cancel(activity, leaderId, "场地不可用");
        mvc.perform(get(path).header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activity.auditStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.data.activity.cancelReason").value("场地不可用"));
        mvc.perform(get("/api/activities/" + activity)).andExpect(status().isNotFound());
    }

    @Test
    void finishedActivityShowsCheckedInStatus() throws Exception {
        long activity = openActivity(10);
        long registration = registrations.register(activity, studentId);
        moveToInProgress(activity);
        attendance.checkIn(registration, leaderId);
        moveToFinished(activity);
        mvc.perform(get("/api/me/activities/" + activity).header("satoken", token(studentId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.registrationStatus").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data.activity.phase").value("FINISHED"));
    }

    @Test
    void detailRequiresStudentAndOwnRegistration() throws Exception {
        long activity = openActivity(10);
        registrations.register(activity, studentId);
        String path = "/api/me/activities/" + activity;
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("satoken", token(otherStudentId)).param("userId", String.valueOf(studentId)))
                .andExpect(status().isNotFound());
        mvc.perform(get(path).header("satoken", token("admin", "admin123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/me/activities/0").header("satoken", token(studentId)))
                .andExpect(status().isBadRequest());
    }

    private String token(long userId) throws Exception {
        return token(userMapper.selectById(userId).getStudentNo(), "Password123");
    }

    private String token(String account, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("studentNo", account, "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
