package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NotificationFlowTest extends ActivityFlowTestSupport {
    @Autowired MockMvc mvc;
    @Autowired JoinApplicationService joins;
    @Autowired ActivityRegistrationService registrations;
    @Autowired JdbcTemplate jdbc;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    String token(long id) throws Exception {
        return json.readTree(mvc.perform(post("/api/auth/login").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new UserLoginDTO(userMapper.selectById(id).getStudentNo(), "Password123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data").path("tokenValue").asText();
    }
    @Test
    void businessEventsDeliverPrivateMessagesAndReadStateIsScopedToRecipient() throws Exception {
        String student = token(studentId);
        mvc.perform(get("/api/me/notifications").header("satoken", student)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
        long application = joins.apply(clubId, studentId, "申请");
        joins.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.REJECT, "原因".repeat(250)));
        mvc.perform(get("/api/me/notifications/unread-count").header("satoken", student))
                .andExpect(jsonPath("$.data.count").value(1));
        long message = jdbc.queryForObject("select id from notification where user_id=?", Long.class, studentId);
        mvc.perform(get("/api/me/notifications").header("satoken", token(otherStudentId)))
                .andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(patch("/api/me/notifications/" + message + "/read").header("satoken", token(otherStudentId)))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/me/notifications/" + message + "/read").header("satoken", student)).andExpect(status().isOk());
        mvc.perform(patch("/api/me/notifications/" + message + "/read").header("satoken", student)).andExpect(status().isOk());
        mvc.perform(get("/api/me/notifications").param("readStatus", "READ").header("satoken", student))
                .andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.records[0].isRead").value(true))
                .andExpect(jsonPath("$.data.records[0].userId").doesNotExist());
        long activity = openActivity(3);
        registrations.register(activity, studentId);
        long other = registrations.register(activity, otherStudentId);
        registrations.cancel(other, otherStudentId);
        activityService.cancel(activity, leaderId, "场地维修");
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_APPROVED'", Integer.class, leaderId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_CANCELLED'", Integer.class, studentId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_CANCELLED'", Integer.class, otherStudentId)).isZero();
        mvc.perform(patch("/api/me/notifications/read-all").header("satoken", student)).andExpect(status().isOk());
        mvc.perform(get("/api/me/notifications/unread-count").header("satoken", student)).andExpect(jsonPath("$.data.count").value(0));
        mvc.perform(get("/api/me/notifications").param("readStatus", "INVALID").header("satoken", student)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/me/notifications")).andExpect(status().isUnauthorized());
        long nextApplication = joins.apply(clubId, studentId, "再次申请");
        joins.decide(nextApplication, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='JOIN_APPROVED'", Integer.class, studentId)).isEqualTo(1);
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        long draft = activityService.create(leaderId, new edu.fjut.clubactivity.activity.dto.ActivityAddDTO(clubId, "交接后审核", "说明", "教室", 10,
                now.plusHours(1), now.plusHours(2), now.plusHours(3), now.plusHours(4)));
        activityService.submit(draft, leaderId);
        clubService.transferLeader(clubId, outsiderLeaderId, adminId);
        activityService.decide(draft, adminId, new edu.fjut.clubactivity.activity.dto.ActivityAuditDTO(AuditDecision.REJECT, "补充材料"));
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_REJECTED'", Integer.class, outsiderLeaderId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_REJECTED'", Integer.class, leaderId)).isZero();
    }
}
