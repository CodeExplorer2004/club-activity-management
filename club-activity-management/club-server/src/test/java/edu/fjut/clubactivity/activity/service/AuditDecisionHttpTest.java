package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.club.mapper.JoinApplicationMapper;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditDecisionHttpTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JoinApplicationService applications;
    @Autowired private JoinApplicationMapper applicationMapper;

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "\"0\"", "\"1\""})
    void activityApprovalRejectsOrdinalInsteadOfChangingState(String value) throws Exception {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        long activity = activityService.create(leaderId, new ActivityAddDTO(clubId, unique("审批编码"), "说明", "教室", 10,
                now.plusHours(1), now.plusHours(2), now.plusHours(3), now.plusHours(4)));
        activityService.submit(activity, leaderId);
        mvc.perform(patch("/api/admin/activities/{id}/decision", activity).header("satoken", token(adminId, "admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":" + value + ",\"reason\":\"审核理由\"}"))
                .andExpect(status().isBadRequest());
        assertThat(activityMapper.selectById(activity).getAuditStatus()).isEqualTo("PENDING");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "\"0\"", "\"1\""})
    void membershipApprovalRejectsOrdinalInsteadOfChangingState(String value) throws Exception {
        long application = applications.apply(clubId, studentId, "申请加入");
        mvc.perform(patch("/api/leader/join-applications/{id}", application).header("satoken", token(leaderId, "Password123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":" + value + ",\"reason\":\"审核理由\"}"))
                .andExpect(status().isBadRequest());
        assertThat(applicationMapper.selectById(application).getStatus()).isEqualTo("PENDING");
    }

    private String token(long userId, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("studentNo", userMapper.selectById(userId).getStudentNo(), "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
