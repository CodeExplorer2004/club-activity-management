package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.notification.service.NotificationService;
import edu.fjut.clubactivity.notification.mapper.NotificationMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:notification_rollback;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class NotificationRollbackTest extends ActivityFlowTestSupport {
    @Autowired NotificationService notifications;
    @Autowired PlatformTransactionManager transactions;
    @Autowired JdbcTemplate jdbc;
    @Autowired ActivityRegistrationService registrations;
    @MockitoSpyBean NotificationMapper mapper;
    @Test
    void businessRollbackDoesNotLeaveMessagesAndMessageFailureRollsBackCancellation() {
        long activity = openActivity(2);
        registrations.register(activity, studentId);
        int before = jdbc.queryForObject("select count(*) from notification", Integer.class);
        assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
            notifications.send(List.of(studentId), "JOIN_APPROVED", "测试", "测试回滚");
            throw new IllegalStateException("模拟后续业务失败");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("select count(*) from notification", Integer.class)).isEqualTo(before);
        doThrow(new IllegalStateException("模拟消息写入失败")).when(mapper).insertForUsers(anyList(), anyString(), anyString(), anyString());
        assertThatThrownBy(() -> activityService.cancel(activity, leaderId, "取消测试")).isInstanceOf(IllegalStateException.class);
        assertThat(activityService.requireActivity(activity).getAuditStatus()).isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("select status from activity_registration where activity_id=? and user_id=?", String.class, activity, studentId)).isEqualTo("REGISTERED");
        assertThat(jdbc.queryForObject("select count(*) from notification", Integer.class)).isEqualTo(before);
    }
}
