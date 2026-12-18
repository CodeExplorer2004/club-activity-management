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
    @Autowired private org.mybatis.spring.SqlSessionTemplate sqlSessions;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    private edu.fjut.clubactivity.activity.mapper.ActivityMapper spyActivities;

    @AfterEach
    void removeCommittedFixtures() {
        jdbc.update("delete from notification where user_id in (?,?,?,?)", leaderId, outsiderLeaderId, studentId, otherStudentId);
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

    @Test
    void anAuditInProgressCannotApproveAWithdrawnAndResubmittedRevision() throws Exception {
        long activity = openActivity(2);
        jdbc.update("update activity_info set audit_status='PENDING' where id=?", activity);
        var original = activityService.requireActivity(activity);
        var ready = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var realActivities = sqlSessions.getMapper(edu.fjut.clubactivity.activity.mapper.ActivityMapper.class);
        org.mockito.Mockito.doAnswer(invocation -> {
            if (Thread.currentThread().getName().equals("race-activity-audit")) {
                ready.countDown();
                if (!release.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("release timeout");
            }
            return realActivities.update(invocation.getArgument(0), invocation.getArgument(1));
        }).when(spyActivities).update(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        try (var pool = Executors.newFixedThreadPool(2)) {
            var audit = pool.submit(() -> {
                Thread.currentThread().setName("race-activity-audit");
                activityService.decide(activity, adminId, new edu.fjut.clubactivity.activity.dto.ActivityAuditDTO(
                        edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));
                return true;
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            var resubmit = pool.submit(() -> {
                try { activityService.withdraw(activity, leaderId); }
                catch (BusinessException noLongerPending) {
                    assertThat(noLongerPending.getMessage()).isEqualTo("只有待审核活动可以撤回，请刷新状态");
                    return false;
                }
                activityService.update(activity, leaderId, new edu.fjut.clubactivity.activity.dto.ActivityAddDTO(
                        clubId, "修改后的新提交", original.getDescription(), original.getLocation(), original.getCapacity(),
                        original.getSignupStartAt(), original.getSignupEndAt(), original.getStartAt(), original.getEndAt()));
                activityService.submit(activity, leaderId);
                return true;
            });
            try { resubmit.get(1, TimeUnit.SECONDS); }
            catch (java.util.concurrent.TimeoutException waitingForAuditLock) { /* 审核持锁时撤回必须等待。 */ }
            finally { release.countDown(); }
            audit.get(10, TimeUnit.SECONDS);
            boolean resubmitted = resubmit.get(10, TimeUnit.SECONDS);
            assertThat(activityService.requireActivity(activity).getAuditStatus()).isEqualTo(resubmitted ? "PENDING" : "APPROVED");
        } finally { release.countDown(); }
    }

    @Test
    void anOldWithdrawalCannotWithdrawContentRejectedEditedAndSubmittedAgainDuringItsRequest() throws Exception {
        long activity = openActivity(2);
        jdbc.update("update activity_info set audit_status='PENDING' where id=?", activity);
        var original = activityService.requireActivity(activity);
        var ready = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var realActivities = sqlSessions.getMapper(edu.fjut.clubactivity.activity.mapper.ActivityMapper.class);
        org.mockito.Mockito.doAnswer(invocation -> {
            if (Thread.currentThread().getName().equals("race-activity-withdraw")) {
                ready.countDown();
                if (!release.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("release timeout");
            }
            return realActivities.update(invocation.getArgument(0), invocation.getArgument(1));
        }).when(spyActivities).update(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        try (var pool = Executors.newFixedThreadPool(2)) {
            var withdrawal = pool.submit(() -> {
                Thread.currentThread().setName("race-activity-withdraw");
                activityService.withdraw(activity, leaderId);
                return true;
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            var resubmit = pool.submit(() -> {
                try {
                    activityService.decide(activity, adminId, new edu.fjut.clubactivity.activity.dto.ActivityAuditDTO(
                            edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "修改后再提交"));
                } catch (BusinessException noLongerPending) {
                    assertThat(noLongerPending.getMessage()).isEqualTo("只有待审核活动可以审批");
                    return false;
                }
                activityService.update(activity, leaderId, new edu.fjut.clubactivity.activity.dto.ActivityAddDTO(
                        clubId, "撤回请求期间的新内容", original.getDescription(), original.getLocation(), original.getCapacity(),
                        original.getSignupStartAt(), original.getSignupEndAt(), original.getStartAt(), original.getEndAt()));
                activityService.submit(activity, leaderId);
                return true;
            });
            try { resubmit.get(1, TimeUnit.SECONDS); }
            catch (java.util.concurrent.TimeoutException waitingForWithdrawalLock) { /* 撤回持锁时审批必须等待。 */ }
            finally { release.countDown(); }
            withdrawal.get(10, TimeUnit.SECONDS);
            boolean resubmitted = resubmit.get(10, TimeUnit.SECONDS);
            assertThat(activityService.requireActivity(activity).getAuditStatus()).isEqualTo(resubmitted ? "PENDING" : "DRAFT");
        } finally { release.countDown(); }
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
