package edu.fjut.clubactivity;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.service.ActivityRegistrationService;
import edu.fjut.clubactivity.activity.service.ActivityReviewService;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.service.AttendanceService;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.club.service.JoinApplicationService;
import edu.fjut.clubactivity.dashboard.service.DashboardService;
import edu.fjut.clubactivity.dashboard.vo.DashboardVO;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CoreFlowIntegrationTest {

    @Autowired private AuthService authService;
    @Autowired private ClubService clubService;
    @Autowired private JoinApplicationService joinApplicationService;
    @Autowired private ActivityService activityService;
    @Autowired private ActivityRegistrationService registrationService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private ActivityReviewService reviewService;
    @Autowired private DashboardService dashboardService;
    @Autowired private UserMapper userMapper;
    @Autowired private ActivityMapper activityMapper;

    @Test
    void completeCoreBusinessFlowProducesConsistentStatistics() {
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        long leaderId = authService.register(new UserRegisterDTO(unique("leader"), "完整流程负责人", "Password123"));
        long studentId = authService.register(new UserRegisterDTO(unique("student"), "完整流程学生", "Password123"));
        long clubId = clubService.create(new ClubAddDTO(unique("完整流程社团"), "端到端流程", leaderId), adminId);

        long joinId = joinApplicationService.apply(clubId, studentId, "希望加入");
        joinApplicationService.decide(joinId, leaderId, new JoinApplicationAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

        LocalDateTime now = LocalDateTime.now().withNano(0);
        long activityId = activityService.create(leaderId, new ActivityAddDTO(
                clubId, unique("完整流程活动"), "端到端流程", "报告厅", 20,
                now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3)));
        activityService.submit(activityId, leaderId);
        activityService.decide(activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));
        long registrationId = registrationService.register(activityId, studentId);

        Activity activity = activityMapper.selectById(activityId);
        activity.setSignupStartAt(now.minusDays(2));
        activity.setSignupEndAt(now.minusDays(1));
        activity.setStartAt(now.minusMinutes(5));
        activity.setEndAt(now.plusMinutes(30));
        activityMapper.updateById(activity);
        attendanceService.checkIn(registrationId, leaderId);

        activity.setEndAt(now.minusMinutes(1));
        activityMapper.updateById(activity);
        reviewService.review(activityId, studentId, 5, "完整流程成功");

        DashboardVO summary = dashboardService.adminSummary();
        assertThat(summary.registrationCount()).isGreaterThanOrEqualTo(1);
        assertThat(summary.attendanceCount()).isGreaterThanOrEqualTo(1);
        assertThat(summary.reviewCount()).isGreaterThanOrEqualTo(1);
    }

    private String unique(String prefix) {
        return prefix + System.nanoTime();
    }
}
