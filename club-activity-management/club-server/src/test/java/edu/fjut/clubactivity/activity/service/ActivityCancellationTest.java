package edu.fjut.clubactivity.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ActivityCancellationTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private AttendanceService attendance;
    @Autowired private ActivityReviewService reviews;
    @Autowired private ActivityRegistrationMapper registrationMapper;
    @MockitoSpyBean private Clock clock;

    @Test
    void cancellationPreservesHistoryCancelsValidRegistrationsAndRejectsFurtherParticipation() throws Exception {
        long activity = openActivity(3);
        long first = registrations.register(activity, studentId);
        long second = registrations.register(activity, otherStudentId);
        registrations.cancel(second, otherStudentId);
        var earlierCancellation = registrationMapper.selectById(second).getCancelledAt();
        mvc.perform(get("/api/leader/activities").header("satoken", token(leaderId)))
                .andExpect(jsonPath("$.data.records[0].canCancel").value(true));
        cancel(activity, leaderId, "  场地维修  ", 200);
        mvc.perform(get("/api/leader/activities").header("satoken", token(leaderId)))
                .andExpect(jsonPath("$.data.records[0].canCancel").value(false));
        assertThat(activityService.detailForLeader(activity, leaderId)).extracting("auditStatus", "phase")
                .containsExactly("CANCELLED", "CANCELLED");
        assertThat(registrationMapper.selectById(first).getStatus()).isEqualTo("CANCELLED");
        assertThat(registrationMapper.selectById(first).getCancelledAt()).isNotNull();
        assertThat(registrationMapper.selectById(second).getCancelledAt()).isEqualTo(earlierCancellation);
        assertThat(registrationMapper.selectCount(Wrappers.<ActivityRegistration>lambdaQuery().eq(ActivityRegistration::getActivityId, activity)))
                .isEqualTo(2);
        assertThat(activityService.listPublished(new PageQuery(1, 100), "ALL", "").records()).extracting("id").doesNotContain(activity);
        assertThat(activityService.listForLeader(leaderId, new PageQuery(1, 100), "ACTIVE").records()).extracting("id").doesNotContain(activity);
        mvc.perform(get("/api/me/registrations").header("satoken", token(studentId)))
                .andExpect(jsonPath("$.data.records[0].activityCancelReason").value("场地维修"))
                .andExpect(jsonPath("$.data.records[0].activityAuditStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.data.records[0].canReview").value(false));
        assertThatThrownBy(() -> registrations.register(activity, studentId)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> attendance.checkIn(first, leaderId)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> reviews.review(activity, studentId, 5, "评价")).isInstanceOf(BusinessException.class);
        cancel(activity, leaderId, "重复取消", 400);
    }

    @Test
    void pendingCanBeCancelledButDraftRejectedAndStartedActivitiesCannot() throws Exception {
        LocalDateTime now = LocalDateTime.now(clock);
        long draft = activityService.create(leaderId, new ActivityAddDTO(clubId, "待审取消", "说明", "教室", 10,
                now.plusHours(1), now.plusHours(2), now.plusHours(3), now.plusHours(4)));
        cancel(draft, leaderId, "取消", 400);
        activityService.submit(draft, leaderId);
        activityService.decide(draft, adminId, new edu.fjut.clubactivity.activity.dto.ActivityAuditDTO(
                edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "补充安排"));
        cancel(draft, leaderId, "取消驳回活动", 400);
        activityService.submit(draft, leaderId);
        cancel(draft, leaderId, "取消待审活动", 200);
        assertThat(activityService.listPending(new PageQuery(1, 100)).records()).extracting("id").doesNotContain(draft);
        long started = openActivity(1);
        LocalDateTime start = activityMapper.selectById(started).getStartAt();
        org.mockito.Mockito.doReturn(start.atZone(clock.getZone()).toInstant()).when(clock).instant();
        mvc.perform(get("/api/leader/activities").header("satoken", token(leaderId)))
                .andExpect(jsonPath("$.data.records[0].id").value(started))
                .andExpect(jsonPath("$.data.records[0].canCancel").value(false));
        cancel(started, leaderId, "到开始端点", 400);
        assertThat(activityService.requireActivity(started).getAuditStatus()).isEqualTo("APPROVED");
    }

    @Test
    void cancellationEnforcesRoleOwnershipAndReasonWithoutChangingState() throws Exception {
        long activity = openActivity(1);
        String path = "/api/leader/activities/" + activity + "/cancel";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"取消\"}"))
                .andExpect(status().isUnauthorized());
        cancel(activity, studentId, "取消", 403);
        cancel(activity, adminId, "取消", 403);
        cancel(activity, outsiderLeaderId, "取消", 403);
        cancel(activity, leaderId, " ", 400);
        cancel(activity, leaderId, "字".repeat(501), 400);
        assertThat(activityService.requireActivity(activity).getAuditStatus()).isEqualTo("APPROVED");
    }

    private void cancel(long activity, long userId, String reason, int expectedStatus) throws Exception {
        mvc.perform(post("/api/leader/activities/" + activity + "/cancel").header("satoken", token(userId))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("reason", reason))))
                .andExpect(status().is(expectedStatus));
    }
    private String token(long userId) throws Exception {
        var user = userMapper.selectById(userId);
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new UserLoginDTO(user.getStudentNo(), userId == adminId ? "admin123" : "Password123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("tokenValue").asText();
    }
}
