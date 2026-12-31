package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import cn.dev33.satoken.stp.StpUtil;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminActivityRecordTest extends ActivityFlowTestSupport {
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    @org.springframework.beans.factory.annotation.Value("${club.demo-admin.password}") String adminPassword;

    @Test
    void databaseFiltersAndOrdersRealProcessingTimesBeforePaginationIncludingDisabledClubs() {
        long first = openActivity(10);
        long second = openActivity(10);
        long cancelled = openActivity(10);
        long missing = openActivity(10);
        activityService.cancel(cancelled, leaderId, "场地关闭");
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 12, 0);
        jdbc.update("update activity_audit set audited_at = ? where activity_id in (?, ?)", time, first, second);
        jdbc.update("update activity_info set cancelled_at = ? where id = ?", time.plusDays(1), cancelled);
        jdbc.update("delete from activity_audit where activity_id = ?", missing);
        jdbc.update("update club_info set status = 'DISABLED' where id = ?", clubId);
        String title = activityMapper.selectById(first).getTitle();
        assertThat(activityService.listProcessed(new PageQuery(1, 10), "ALL", title).records()).extracting("id").containsExactly(first);
        String club = activityService.detailForAdmin(first).clubName();
        var all = activityService.listProcessed(new PageQuery(1, 10), "ALL", club);
        assertThat(all.total()).isEqualTo(4);
        assertThat(all.records()).extracting("id").containsExactly(cancelled, second, first, missing);
        assertThat(all.records().getLast().lastProcessedAt()).isNull();
        assertThat(activityService.listProcessed(new PageQuery(2, 1), "ALL", club).records()).extracting("id").containsExactly(second);
        assertThat(activityService.listProcessed(new PageQuery(5, 1), "ALL", club).records()).isEmpty();
        assertThat(activityService.listProcessed(new PageQuery(1, 10), "CANCELLED", club).records()).extracting("id").containsExactly(cancelled);
        assertThat(activityService.listAudits(missing, new PageQuery(1, 10)).records()).isEmpty();
        assertThat(activityService.detailForAdmin(cancelled).cancelReason()).isEqualTo("场地关闭");
        assertThatThrownBy(() -> activityService.detailPublished(cancelled)).isInstanceOf(BusinessException.class);
    }

    @Test
    void resubmissionKeepsAuditsButMovesOutOfProcessedUntilDecided() {
        LocalDateTime now = LocalDateTime.now().plusDays(1);
        long id = activityService.create(leaderId, new ActivityAddDTO(clubId, unique("多次审核"), "安排", "教室", 10,
                now, now.plusHours(1), now.plusHours(2), now.plusHours(3)));
        activityService.submit(id, leaderId);
        activityService.decide(id, adminId, new ActivityAuditDTO(AuditDecision.REJECT, "补充安排"));
        activityService.submit(id, leaderId);
        assertThat(activityService.listProcessed(new PageQuery(1, 100), "ALL", "多次审核").records()).isEmpty();
        assertThat(activityService.listPending(new PageQuery(1, 100)).records()).extracting("id").contains(id);
        activityService.decide(id, adminId, new ActivityAuditDTO(AuditDecision.APPROVE, null));
        jdbc.update("update activity_audit set audited_at = ? where activity_id = ?", now, id);
        jdbc.update("update sys_user set real_name = '当前姓名' where id = ?", adminId);
        var latest = activityService.listAudits(id, new PageQuery(1, 1));
        assertThat(latest.total()).isEqualTo(2);
        assertThat(latest.records().getFirst().decision()).isEqualTo("APPROVE");
        assertThat(latest.records().getFirst().auditorName()).isEqualTo("当前姓名");
        var older = activityService.listAudits(id, new PageQuery(2, 1));
        assertThat(older.records().getFirst().decision()).isEqualTo("REJECT");
        assertThat(older.records().getFirst().reason()).isEqualTo("补充安排");
        assertThat(activityService.listAudits(id, new PageQuery(3, 1)).records()).isEmpty();
    }

    @Test
    void adminOnlyEndpointsValidateStatusPaginationIdsAndMissingActivities() throws Exception {
        long id = openActivity(10);
        String[] paths = {"/api/admin/activities/processed", "/api/admin/activities/" + id, "/api/admin/activities/" + id + "/audits"};
        for (String path : paths) mvc.perform(get(path)).andExpect(status().isUnauthorized());
        for (long user : new long[] {studentId, leaderId, adminId}) {
            String body = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(java.util.Map.of("studentNo", userMapper.selectById(user).getStudentNo(),
                            "password", user == adminId ? adminPassword : "Password123"))))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String token = json.readTree(body).path("data").path("tokenValue").asText();
            try {
                for (String path : paths) mvc.perform(get(path).header("satoken", token))
                        .andExpect(user == adminId ? status().isOk() : status().isForbidden());
                if (user == adminId) {
                    mvc.perform(get(paths[0]).header("satoken", token).param("status", "PENDING")).andExpect(status().isBadRequest());
                    mvc.perform(get(paths[0]).header("satoken", token).param("page", "0")).andExpect(status().isBadRequest());
                    mvc.perform(get(paths[2]).header("satoken", token).param("size", "101")).andExpect(status().isBadRequest());
                    mvc.perform(get("/api/admin/activities/0").header("satoken", token)).andExpect(status().isBadRequest());
                    mvc.perform(get("/api/admin/activities/99999999/audits").header("satoken", token)).andExpect(status().isNotFound());
                    mvc.perform(get("/api/admin/activities/99999999").header("satoken", token)).andExpect(status().isNotFound());
                }
            } finally { StpUtil.logoutByTokenValue(token); }
        }
    }
}
