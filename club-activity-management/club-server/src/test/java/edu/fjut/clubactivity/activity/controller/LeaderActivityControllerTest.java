package edu.fjut.clubactivity.activity.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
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
class LeaderActivityControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuthService authService;
    @Autowired private ClubService clubService;
    @Autowired private ActivityService activityService;
    @Autowired private UserMapper userMapper;

    private String leaderStudentNo;
    private String studentStudentNo;
    private long activityId;
    private ActivityAddDTO updatedRequest;

    @BeforeEach
    void setUp() {
        String suffix = Long.toString(System.nanoTime());
        leaderStudentNo = "leader" + suffix;
        studentStudentNo = "student" + suffix;
        long leaderId = authService.register(
                new UserRegisterDTO(leaderStudentNo, "接口测试负责人", "Password123"));
        authService.register(new UserRegisterDTO(studentStudentNo, "接口测试学生", "Password123"));
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        long clubId = clubService.create(new ClubAddDTO(
                "接口测试社团" + suffix, "验证活动修改接口", leaderId), adminId);

        LocalDateTime base = LocalDateTime.now().plusDays(1).withNano(0);
        ActivityAddDTO original = new ActivityAddDTO(
                clubId, "待整改活动", "原活动说明", "报告厅A", 20,
                base, base.plusDays(1), base.plusDays(2), base.plusDays(2).plusHours(2));
        activityId = activityService.create(leaderId, original);
        activityService.submit(activityId, leaderId);
        activityService.decide(activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "请补充安全方案"));

        updatedRequest = new ActivityAddDTO(
                clubId, "整改活动", "已通过接口补充安全方案", "报告厅B", 30,
                base.plusDays(1), base.plusDays(2), base.plusDays(3), base.plusDays(3).plusHours(3));
    }

    @Test
    void leaderCanUpdateOwnRejectedActivityThroughPutEndpoint() throws Exception {
        String token = loginAndGetToken(leaderStudentNo);

        mockMvc.perform(put("/api/leader/activities/{id}", activityId)
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/leader/activities").header("satoken", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].description")
                        .value("已通过接口补充安全方案"))
                .andExpect(jsonPath("$.data.records[0].rejectReason").value("请补充安全方案"));
    }

    @Test
    void studentCannotCallLeaderUpdateEndpoint() throws Exception {
        String token = loginAndGetToken(studentStudentNo);

        mockMvc.perform(put("/api/leader/activities/{id}", activityId)
                        .header("satoken", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void leaderCanWithdrawPendingThenEditAndResubmit() throws Exception {
        String token = loginAndGetToken(leaderStudentNo);
        mockMvc.perform(post("/api/leader/activities/" + activityId + "/submit").header("satoken", token)).andExpect(status().isOk());
        mockMvc.perform(post("/api/leader/activities/" + activityId + "/withdraw").header("satoken", token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/leader/activities").header("satoken", token))
                .andExpect(jsonPath("$.data.records[0].auditStatus").value("DRAFT"));
        org.assertj.core.api.Assertions.assertThat(activityService.listPending(new edu.fjut.clubactivity.common.PageQuery(1, 100)).records())
                .extracting("id").doesNotContain(activityId);
        mockMvc.perform(put("/api/leader/activities/" + activityId).header("satoken", token).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatedRequest))).andExpect(status().isOk());
        mockMvc.perform(post("/api/leader/activities/" + activityId + "/submit").header("satoken", token)).andExpect(status().isOk());
    }

    @Test
    void withdrawalRequiresPendingStateLeaderRoleAndOwnership() throws Exception {
        String path = "/api/leader/activities/" + activityId + "/withdraw";
        mockMvc.perform(post(path)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(path).header("satoken", loginAndGetToken(studentStudentNo))).andExpect(status().isForbidden());
        String token = loginAndGetToken(leaderStudentNo);
        mockMvc.perform(post(path).header("satoken", token)).andExpect(status().isBadRequest());
        long outsider = authService.register(new UserRegisterDTO("2026120951", "其他负责人", "Password123"));
        long admin = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getStudentNo, "admin")).getId();
        clubService.create(new ClubAddDTO("撤回边界社团", "边界", outsider), admin);
        mockMvc.perform(post("/api/leader/activities/" + activityId + "/submit").header("satoken", token)).andExpect(status().isOk());
        mockMvc.perform(post(path).header("satoken", loginAndGetToken("2026120951"))).andExpect(status().isForbidden());
        activityService.decide(activityId, admin, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));
        mockMvc.perform(post(path).header("satoken", token)).andExpect(status().isBadRequest());
    }

    private String loginAndGetToken(String studentNo) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginPayload(studentNo, "Password123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return json.path("data").path("tokenValue").asText();
    }

    private record LoginPayload(String studentNo, String password) {
    }
}
