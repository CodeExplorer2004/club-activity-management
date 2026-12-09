package edu.fjut.clubactivity.dashboard.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.service.ClubService;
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
class DashboardServiceTest {

    @Autowired private DashboardService dashboardService;
    @Autowired private AuthService authService;
    @Autowired private ClubService clubService;
    @Autowired private ActivityService activityService;
    @Autowired private UserMapper userMapper;

    @Test
    void summaryCountsCreatedClubAndApprovedActivity() {
        long adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        long leaderId = authService.register(new UserRegisterDTO(unique("leader"), "统计负责人", "Password123"));
        long clubId = clubService.create(new ClubAddDTO(unique("统计社团"), "统计测试", leaderId), adminId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        long activityId = activityService.create(leaderId, new ActivityAddDTO(
                clubId, unique("统计活动"), "统计测试", "教室", 20,
                now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3)));
        activityService.submit(activityId, leaderId);
        activityService.decide(activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

        DashboardVO summary = dashboardService.adminSummary();

        assertThat(summary.userCount()).isGreaterThanOrEqualTo(2);
        assertThat(summary.clubCount()).isGreaterThanOrEqualTo(1);
        assertThat(summary.activityCount()).isGreaterThanOrEqualTo(1);
        assertThat(summary.clubActivityCounts()).anySatisfy(item -> {
            assertThat(item.clubId()).isEqualTo(clubId);
            assertThat(item.activityCount()).isEqualTo(1);
        });
    }

    private String unique(String prefix) {
        return prefix + System.nanoTime();
    }
}
