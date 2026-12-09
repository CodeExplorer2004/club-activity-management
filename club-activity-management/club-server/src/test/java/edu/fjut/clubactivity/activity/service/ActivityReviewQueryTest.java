package edu.fjut.clubactivity.activity.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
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
class ActivityReviewQueryTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private AttendanceService attendance;
    @Autowired private ActivityReviewService reviews;

    @Test
    void studentSeesOnlyOwnImmutableReviewsWithServerPaging() throws Exception {
        finishedWithReviews(4, "读书收获");
        long latest = finishedWithReviews(5, "摄影收获");
        String token = token(studentId);
        mvc.perform(get("/api/me/reviews").header("satoken", token).param("size", "1").param("userId", String.valueOf(otherStudentId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].activityId").value(latest))
                .andExpect(jsonPath("$.data.records[0].score").value(5))
                .andExpect(jsonPath("$.data.records[0].content").value("摄影收获"))
                .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/me/reviews").header("satoken", token).param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records[0].content").value("读书收获"));
    }

    @Test
    void ownReviewsRequireStudentAndValidatePaging() throws Exception {
        mvc.perform(get("/api/me/reviews")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/reviews").header("satoken", token(adminId))).andExpect(status().isForbidden());
        String token = token(studentId);
        mvc.perform(get("/api/me/reviews").header("satoken", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0)).andExpect(jsonPath("$.data.records").isEmpty());
        mvc.perform(get("/api/me/reviews").header("satoken", token).param("size", "101")).andExpect(status().isBadRequest());
    }

    private long finishedWithReviews(int score, String content) {
        long activity = openActivity(3);
        long first = registrations.register(activity, studentId);
        long second = registrations.register(activity, otherStudentId);
        moveToInProgress(activity);
        attendance.checkIn(first, leaderId);
        attendance.checkIn(second, leaderId);
        moveToFinished(activity);
        reviews.review(activity, studentId, score, content);
        reviews.review(activity, otherStudentId, 2, "其他人的反馈");
        return activity;
    }
    private String token(long userId) throws Exception {
        var user = userMapper.selectById(userId);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new UserLoginDTO(user.getStudentNo(), userId == adminId ? "admin123" : "Password123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
