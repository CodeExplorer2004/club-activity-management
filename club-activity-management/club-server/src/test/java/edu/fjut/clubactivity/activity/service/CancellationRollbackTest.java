package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class CancellationRollbackTest extends ActivityFlowTestSupport {
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private ActivityRegistrationMapper registrationMapper;

    @Test
    void registrationUpdateFailureRollsBackActivityCancellationInTheServiceTransaction() {
        long activity = openActivity(2);
        long registration = registrations.register(activity, studentId);
        org.mockito.Mockito.doThrow(new IllegalStateException("模拟报名写入失败")).when(registrationMapper)
                .update(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        assertThatThrownBy(() -> activityService.cancel(activity, leaderId, "场地维修"))
                .isInstanceOf(IllegalStateException.class).hasMessage("模拟报名写入失败");
        assertThat(activityService.requireActivity(activity).getAuditStatus()).isEqualTo("APPROVED");
        assertThat(activityService.requireActivity(activity).getCancelReason()).isNull();
        assertThat(registrationMapper.selectById(registration).getStatus()).isEqualTo("REGISTERED");
    }

    @AfterEach
    void cleanupCommittedFixtures() {
        jdbc.update("delete from notification where user_id in (?,?,?,?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
        String clubs = "select id from club_info where leader_user_id in (?,?)";
        String activities = "select id from activity_info where club_id in (" + clubs + ")";
        jdbc.update("delete from activity_registration where activity_id in (" + activities + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_audit where activity_id in (" + activities + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_info where club_id in (" + clubs + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from club_member where club_id in (" + clubs + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from club_info where leader_user_id in (?,?)", leaderId, outsiderLeaderId);
        jdbc.update("delete from sys_user_role where user_id in (?,?,?,?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
        jdbc.update("delete from sys_user where id in (?,?,?,?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
    }
}
