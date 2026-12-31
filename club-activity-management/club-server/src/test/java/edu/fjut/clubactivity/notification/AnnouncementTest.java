package edu.fjut.clubactivity.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.service.ClubMembershipService;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AnnouncementTest {
    private static final String PATH = "/api/announcements";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AuthService auth;
    @Autowired ClubService clubs;
    @Autowired JoinApplicationService applications;
    @Autowired ClubMembershipService members;
    @Value("${club.demo-admin.password}") String adminPassword;
    long adminId, leaderId, studentId, clubId;
    String admin, leader, student;

    @BeforeEach
    void prepare() throws Exception {
        adminId = jdbc.queryForObject("select id from sys_user where student_no = 'admin'", Long.class);
        leaderId = auth.register(new UserRegisterDTO("2026122901", "摄影负责人", "Password123"));
        studentId = auth.register(new UserRegisterDTO("2026122902", "学生", "Password123"));
        clubId = clubs.create(new ClubAddDTO("公告摄影社", "摄影", leaderId), adminId);
        admin = token("admin", adminPassword);
        leader = token("2026122901", "Password123");
        student = token("2026122902", "Password123");
    }

    @Test
    void visibleScopeIsAppliedBeforePagingAndRecheckedWhenOpeningDetail() throws Exception {
        publish(admin, null, "全校").andExpect(status().isOk());
        publish(leader, clubId, "摄影").andExpect(status().isOk());
        long id = idOf("摄影");
        mvc.perform(get(PATH).header("satoken", student).param("size", "1"))
                .andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.records[0].title").value("全校"));
        mvc.perform(get(PATH + "/" + id).header("satoken", student)).andExpect(status().isNotFound());
        mvc.perform(get("/api/me/notifications/unread-count").header("satoken", student)).andExpect(jsonPath("$.data.count").value(0));
        long application = applications.apply(clubId, studentId, "拍照");
        applications.decide(application, leaderId, new JoinApplicationAuditDTO(AuditDecision.APPROVE, null));
        mvc.perform(get(PATH).header("satoken", student).param("size", "1"))
                .andExpect(jsonPath("$.data.total").value(2)).andExpect(jsonPath("$.data.records[0].id").value(id))
                .andExpect(jsonPath("$.data.records[0].publisherName").value("摄影负责人"))
                .andExpect(jsonPath("$.data.records[0].clubName").value("公告摄影社"));
        mvc.perform(get(PATH + "/" + id).header("satoken", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").value("正文"));
        members.leave(clubId, studentId);
        mvc.perform(get(PATH + "/" + id).header("satoken", student)).andExpect(status().isNotFound());
        clubs.changeStatus(clubId, ClubStatus.DISABLED);
        mvc.perform(get(PATH + "/" + id).header("satoken", leader)).andExpect(status().isNotFound());
        mvc.perform(get(PATH + "/" + id).header("satoken", admin)).andExpect(status().isOk());
        publish(admin, clubId, "停用社团").andExpect(status().isNotFound());
        publish(leader, clubId, "停用社团").andExpect(status().isNotFound());
    }

    @Test
    void withdrawalFollowsCurrentOwnershipAndKeepsManagementHistory() throws Exception {
        publish(admin, clubId, "团委").andExpect(status().isOk());
        publish(leader, clubId, "负责人").andExpect(status().isOk());
        long official = idOf("团委");
        long local = idOf("负责人");
        mvc.perform(patch(PATH + "/" + official + "/withdraw").header("satoken", leader)).andExpect(status().isForbidden());
        clubs.transferLeader(clubId, studentId, adminId);
        mvc.perform(patch(PATH + "/" + local + "/withdraw").header("satoken", leader)).andExpect(status().isForbidden());
        mvc.perform(get(PATH + "/manage").header("satoken", student)).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].publisherRole").value("LEADER"));
        mvc.perform(patch(PATH + "/" + local + "/withdraw").header("satoken", student)).andExpect(status().isOk());
        mvc.perform(get(PATH + "/" + local).header("satoken", admin)).andExpect(status().isNotFound());
        mvc.perform(get(PATH).header("satoken", student)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get(PATH + "/manage").header("satoken", admin)).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].withdrawnAt").exists());
        mvc.perform(patch(PATH + "/" + local + "/withdraw").header("satoken", admin)).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select withdrawn_by from announcement where id = ?", Long.class, local)).isEqualTo(studentId);
        mvc.perform(patch(PATH + "/" + official + "/withdraw").header("satoken", admin)).andExpect(status().isOk());
    }

    @Test
    void enforcesLoginRoleClubOwnershipAndInputLimits() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH + "/manage").header("satoken", student)).andExpect(status().isForbidden());
        mvc.perform(get(PATH).header("satoken", student).param("size", "101")).andExpect(status().isBadRequest());
        publish(student, clubId, "越权").andExpect(status().isForbidden());
        publish(leader, null, "全校").andExpect(status().isForbidden());
        long otherClub = clubs.create(new ClubAddDTO("其他社团", "其他", studentId), adminId);
        publish(leader, otherClub, "其他社团").andExpect(status().isForbidden());
        publish(student, otherClub, "其他负责人").andExpect(status().isOk());
        mvc.perform(get(PATH + "/manage").header("satoken", leader)).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(patch(PATH + "/" + idOf("其他负责人") + "/withdraw").header("satoken", leader))
                .andExpect(status().isForbidden());
        publish(admin, null, "   ").andExpect(status().isBadRequest());
        publish(admin, null, "字".repeat(121)).andExpect(status().isBadRequest());
        publish(admin, 0L, "无效社团").andExpect(status().isBadRequest());
        mvc.perform(post(PATH).header("satoken", admin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("title", "超长", "content", "字".repeat(2001)))))
                .andExpect(status().isBadRequest());
    }

    private String token(String user, String password) throws Exception {
        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new UserLoginDTO(user, password)))).andExpect(status().isOk()).andReturn();
        return json.readTree(response.getResponse().getContentAsString()).path("data").path("tokenValue").asText();
    }

    private ResultActions publish(String token, Long clubId, String title) throws Exception {
        var body = json.createObjectNode().put("title", title).put("content", "正文").put("clubId", clubId);
        return mvc.perform(post(PATH).header("satoken", token).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private long idOf(String title) {
        return jdbc.queryForObject("select id from announcement where title = ?", Long.class, title);
    }
}
