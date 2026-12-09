package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.common.BusinessException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

/** 真实事务与线程，定向清理已提交夹具，验证名额和状态竞争。 */
@SpringBootTest
@ActiveProfiles("test")
class RegistrationConcurrencyTest extends ActivityFlowTestSupport {
    @Autowired private ActivityRegistrationService registrations;
    @Autowired private AttendanceService attendance;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void removeCommittedFixtures() {
        String clubs = "select id from club_info where leader_user_id in (?, ?)";
        String activities = "select id from activity_info where club_id in (" + clubs + ")";
        String registrationsSql = "select id from activity_registration where activity_id in (" + activities + ")";
        jdbc.update("delete from activity_attendance where registration_id in (" + registrationsSql + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_review where activity_id in (" + activities + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_registration where activity_id in (" + activities + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_audit where activity_id in (" + activities + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from activity_info where club_id in (" + clubs + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from club_join_application where club_id in (" + clubs + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from club_member where club_id in (" + clubs + ")", leaderId, outsiderLeaderId);
        jdbc.update("delete from club_info where leader_user_id in (?, ?)", leaderId, outsiderLeaderId);
        jdbc.update("delete from sys_user_role where user_id in (?, ?, ?, ?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
        jdbc.update("delete from sys_user where id in (?, ?, ?, ?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
    }

    @Test
    void concurrentApplicantsCannotExceedCapacity() throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            for (int round = 0; round < 5; round++) {
                long activity = openActivity(1);
                var ready = new CountDownLatch(2);
                var start = new CountDownLatch(1);
                var attempts = List.of(studentId, otherStudentId).stream().map(user -> pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
                    try {
                        registrations.register(activity, user);
                        return true;
                    } catch (BusinessException failure) {
                        assertThat(failure.getMessage()).isEqualTo("活动报名人数已满");
                        return false;
                    }
                })).toList();
                assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
                start.countDown();
                int succeeded = 0;
                for (var attempt : attempts) if (attempt.get(15, TimeUnit.SECONDS)) succeeded++;
                assertThat(succeeded).isEqualTo(1);
                assertThat(jdbc.queryForObject("select count(*) from activity_registration where activity_id = ?", Long.class, activity))
                        .isEqualTo(1L);
            }
        }
    }

    @Test
    void concurrentReRegistrationOfCancelledRowOnlySucceedsOnce() throws Exception {
        long activity = openActivity(1);
        long registration = registrations.register(activity, studentId);
        registrations.cancel(registration, studentId);
        assertThat(race(() -> registrations.register(activity, studentId), "不能重复报名同一活动")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from activity_registration where activity_id = ?", Long.class, activity))
                .isEqualTo(1L);
        assertThat(jdbc.queryForObject("select status from activity_registration where id = ?", String.class, registration))
                .isEqualTo("REGISTERED");
    }

    @Test
    void concurrentCheckInWritesOneAttendanceAndConsistentRegistrationState() throws Exception {
        long activity = openActivity(1);
        long registration = registrations.register(activity, studentId);
        moveToInProgress(activity);
        assertThat(race(() -> attendance.checkIn(registration, leaderId), "只有有效报名记录可以签到")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from activity_attendance where registration_id = ?", Long.class, registration))
                .isEqualTo(1L);
        assertThat(jdbc.queryForObject("select status from activity_registration where id = ?", String.class, registration))
                .isEqualTo("CHECKED_IN");
    }

    private int race(Runnable action, String expectedFailure) throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            var attempts = List.of(1, 2).stream().map(ignored -> pool.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
                try {
                    action.run();
                    return 1;
                } catch (BusinessException failure) {
                    assertThat(failure.getMessage()).isEqualTo(expectedFailure);
                    return 0;
                }
            })).toList();
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return attempts.get(0).get(15, TimeUnit.SECONDS) + attempts.get(1).get(15, TimeUnit.SECONDS);
        }
    }
}
