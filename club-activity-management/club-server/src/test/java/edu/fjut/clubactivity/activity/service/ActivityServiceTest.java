package edu.fjut.clubactivity.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ActivityServiceTest {

    @Autowired private ActivityService activityService;
    @Autowired private ClubService clubService;
    @Autowired private AuthService authService;
    @Autowired private UserMapper userMapper;
    @Autowired private Clock businessClock;

    private long clubId;
    private long leaderId;
    private long outsiderLeaderId;
    private long studentId;
    private long adminId;

    @BeforeEach
    void setUp() {
        adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        leaderId = authService.register(new UserRegisterDTO(unique("leader"), "活动负责人", "Password123"));
        outsiderLeaderId = authService.register(new UserRegisterDTO(
                unique("outsiderLeader"), "其他负责人", "Password123"));
        studentId = authService.register(new UserRegisterDTO(unique("student"), "普通学生", "Password123"));
        clubId = clubService.create(new ClubAddDTO(unique("活动社团"), "测试活动流程", leaderId), adminId);
        clubService.create(new ClubAddDTO(
                unique("其他活动社团"), "用于验证活动数据范围", outsiderLeaderId), adminId);
    }

    @Test
    void nonLeaderCannotCreateActivityAndInvalidTimeOrderIsRejected() {
        assertThatThrownBy(() -> activityService.create(studentId, validRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能管理自己负责的社团");

        ActivityAddDTO invalid = new ActivityAddDTO(
                clubId, "时间错误活动", "时间顺序不正确", "教室101", 20,
                LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(3), LocalDateTime.now().plusDays(4));
        assertThatThrownBy(() -> activityService.create(leaderId, invalid))
                .isInstanceOf(BusinessException.class)
                .hasMessage("活动时间顺序不正确");
    }

    @Test
    void leaderSubmitsAndAdminApprovesActivityForPublicList() {
        long activityId = activityService.create(leaderId, validRequest());
        activityService.submit(activityId, leaderId);
        activityService.decide(activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

        Instant now = LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant();
        assertThat(activityService.listPublished(new edu.fjut.clubactivity.common.PageQuery(1, 100), "ALL", "").records()).extracting("id").contains(activityId);
        assertThat(activityService.detailForLeader(activityId, leaderId).auditStatus()).isEqualTo("APPROVED");
    }

    @Test
    void rejectionRequiresReasonAndOnlyPendingActivityCanBeReviewed() {
        long activityId = activityService.create(leaderId, validRequest());

        assertThatThrownBy(() -> activityService.decide(
                activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有待审核活动可以审批");

        activityService.submit(activityId, leaderId);
        assertThatThrownBy(() -> activityService.decide(
                activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, " ")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("驳回活动时必须填写理由");
    }

    @Test
    void phaseUsesBusinessClockEvenWhenJvmDefaultTimezoneChanges() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            LocalDateTime now = LocalDateTime.now(businessClock).withNano(0);
            ActivityAddDTO request = new ActivityAddDTO(
                    clubId, unique("跨时区活动"), "验证业务时区统一", "报告厅", 30,
                    now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3));
            long activityId = activityService.create(leaderId, request);
            activityService.submit(activityId, leaderId);
            activityService.decide(activityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

            assertThat(activityService.listPublished(new edu.fjut.clubactivity.common.PageQuery(1, 100), "ALL", "").records())
                    .filteredOn(item -> item.id() == activityId)
                    .singleElement()
                    .extracting("phase")
                    .isEqualTo("REGISTRATION_OPEN");
            assertThat(activityService.detailForLeader(activityId, leaderId).phase()).isEqualTo("REGISTRATION_OPEN");
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    void leaderCanUpdateRejectedActivityAndKeepReasonUntilResubmission() {
        long activityId = activityService.create(leaderId, validRequest());
        activityService.submit(activityId, leaderId);
        activityService.decide(activityId, adminId,
                new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.REJECT, "请补充安全保障说明"));
        ActivityAddDTO updated = updateRequest();

        activityService.update(activityId, leaderId, updated);

        assertThat(activityService.detailForLeader(activityId, leaderId))
                .extracting("title", "description", "auditStatus", "rejectReason")
                .containsExactly("整改后的活动", "已补充人员分工和安全保障说明",
                        "REJECTED", "请补充安全保障说明");

        activityService.submit(activityId, leaderId);

        assertThat(activityService.detailForLeader(activityId, leaderId))
                .extracting("auditStatus", "rejectReason")
                .containsExactly("PENDING", null);
    }

    @Test
    void leaderCannotUpdateAnotherLeadersActivity() {
        long activityId = activityService.create(leaderId, validRequest());

        assertThatThrownBy(() -> activityService.update(activityId, outsiderLeaderId, updateRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能管理自己负责的社团");
    }

    @Test
    void pendingAndApprovedActivitiesCannotBeUpdated() {
        long pendingActivityId = activityService.create(leaderId, validRequest());
        activityService.submit(pendingActivityId, leaderId);

        assertThatThrownBy(() -> activityService.update(pendingActivityId, leaderId, updateRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有草稿或已驳回活动可以修改");

        long approvedActivityId = activityService.create(leaderId, validRequest());
        activityService.submit(approvedActivityId, leaderId);
        activityService.decide(approvedActivityId, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));

        assertThatThrownBy(() -> activityService.update(approvedActivityId, leaderId, updateRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有草稿或已驳回活动可以修改");
    }

    private ActivityAddDTO validRequest() {
        LocalDateTime base = LocalDateTime.now().plusDays(1).withNano(0);
        return new ActivityAddDTO(
                clubId, unique("人工智能分享会"), "介绍人工智能基础知识", "报告厅", 30,
                base, base.plusDays(1), base.plusDays(2), base.plusDays(2).plusHours(2));
    }

    private ActivityAddDTO updateRequest() {
        LocalDateTime base = LocalDateTime.now().plusDays(3).withNano(0);
        return new ActivityAddDTO(
                clubId, "整改后的活动", "已补充人员分工和安全保障说明", "报告厅B", 40,
                base, base.plusDays(1), base.plusDays(2), base.plusDays(2).plusHours(3));
    }

    private String unique(String prefix) {
        return prefix + System.nanoTime();
    }
}
