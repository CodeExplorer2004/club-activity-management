package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.common.BusinessException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 手动指定临时MySQL库执行，默认H2回归不发现此IT；不能指向业务库。 */
@SpringBootTest
@ActiveProfiles("test")
class MySqlStatusConcurrencyIT extends ActivityFlowTestSupport {
    @Autowired ActivityRegistrationService registrations;
    @Autowired AttendanceService attendance;
    @Autowired PlatformTransactionManager transactions;
    @Autowired SqlSessionTemplate sql;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean ActivityMapper activities;
    @BeforeAll
    static void scratchDatabaseOnly() {
        assertThat(System.getProperty("spring.datasource.url")).contains("/codex_verify_");
    }
    @Test
    void cancellationNotifiesTheRegistrationsCommittedWhileItWaitedForActivityLock() throws Exception {
        long activity = openActivity(3);
        long old = registrations.register(activity, otherStudentId);
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch cancelling = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var signup = pool.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
                activityMapper.selectForUpdate(activity);
                registrations.register(activity, studentId);
                registrations.cancel(old, otherStudentId);
                held.countDown();
                await(release);
            }));
            try {
                assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
                ActivityMapper real = sql.getMapper(ActivityMapper.class);
                doAnswer(call -> { cancelling.countDown(); return real.selectForUpdate(call.getArgument(0)); })
                        .when(activities).selectForUpdate(activity);
                var cancel = pool.submit(() -> activityService.cancel(activity, leaderId, "竞争测试"));
                assertThat(cancelling.await(10, TimeUnit.SECONDS)).isTrue();
                release.countDown();
                signup.get(10, TimeUnit.SECONDS);
                cancel.get(10, TimeUnit.SECONDS);
                assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_CANCELLED'", Integer.class, studentId)).isEqualTo(1);
                assertThat(jdbc.queryForObject("select count(*) from notification where user_id=? and type='ACTIVITY_CANCELLED'", Integer.class, otherStudentId)).isZero();
            } finally { release.countDown(); }
        }
    }
    @Test
    void checkInWaitsForClubStatusAndRejectsAfterDisableCommits() throws Exception {
        long activity = openActivity(2);
        long registration = registrations.register(activity, studentId);
        moveToInProgress(activity);
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch checking = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var stopping = pool.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
                clubService.changeStatus(clubId, ClubStatus.DISABLED);
                held.countDown();
                await(release);
            }));
            try {
                assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
                var check = pool.submit(() -> {
                    checking.countDown();
                    try { attendance.checkIn(registration, leaderId); return "SIGNED"; }
                    catch (BusinessException exception) { return "DISABLED"; }
                });
                assertThat(checking.await(10, TimeUnit.SECONDS)).isTrue();
                // 旧实现直接读到ACTIVE并提交；新实现等待社团锁。
                try { assertThat(check.get(1, TimeUnit.SECONDS)).isEqualTo("DISABLED"); }
                catch (java.util.concurrent.TimeoutException expected) { /* 等待社团状态事务提交。 */ }
                release.countDown();
                stopping.get(10, TimeUnit.SECONDS);
                assertThat(check.get(10, TimeUnit.SECONDS)).isEqualTo("DISABLED");
                assertThat(jdbc.queryForObject("select status from activity_registration where id=?", String.class, registration)).isEqualTo("REGISTERED");
            } finally { release.countDown(); }
        }
    }
    private static void await(CountDownLatch latch) {
        try { if (!latch.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("同步超时"); }
        catch (InterruptedException exception) { Thread.currentThread().interrupt(); throw new IllegalStateException(exception); }
    }
}
