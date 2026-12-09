package edu.fjut.clubactivity.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/** 三组活动闭环测试共享的真实数据准备，不使用业务服务的 mock。 */
abstract class ActivityFlowTestSupport {

    @Autowired protected ActivityService activityService;
    @Autowired protected ClubService clubService;
    @Autowired protected AuthService authService;
    @Autowired protected UserMapper userMapper;
    @Autowired protected ActivityMapper activityMapper;

    protected long adminId;
    protected long leaderId;
    protected long outsiderLeaderId;
    protected long studentId;
    protected long otherStudentId;
    protected long clubId;

    @BeforeEach
    void prepareBaseData() {
        adminId = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, "admin")).getId();
        leaderId = register("leader", "负责人甲");
        outsiderLeaderId = register("otherLeader", "负责人乙");
        studentId = register("student", "参与学生甲");
        otherStudentId = register("otherStudent", "参与学生乙");
        clubId = clubService.create(new ClubAddDTO(unique("闭环测试社团"), "测试活动完整流程", leaderId), adminId);
        clubService.create(new ClubAddDTO(unique("其他社团"), "用于产生另一位负责人", outsiderLeaderId), adminId);
    }

    protected long approvedActivity(int capacity,
                                    LocalDateTime signupStart,
                                    LocalDateTime signupEnd,
                                    LocalDateTime start,
                                    LocalDateTime end) {
        ActivityAddDTO request = new ActivityAddDTO(
                clubId, unique("测试活动"), "活动闭环测试", "报告厅", capacity,
                signupStart, signupEnd, start, end);
        long id = activityService.create(leaderId, request);
        activityService.submit(id, leaderId);
        activityService.decide(id, adminId, new ActivityAuditDTO(edu.fjut.clubactivity.common.enums.AuditDecision.APPROVE, null));
        return id;
    }

    protected long openActivity(int capacity) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        return approvedActivity(capacity, now.minusDays(1), now.plusDays(1),
                now.plusDays(2), now.plusDays(2).plusHours(2));
    }

    protected void moveToInProgress(long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        activity.setSignupStartAt(now.minusDays(2));
        activity.setSignupEndAt(now.minusDays(1));
        activity.setStartAt(now.minusMinutes(10));
        activity.setEndAt(now.plusHours(1));
        activityMapper.updateById(activity);
    }

    protected void moveToFinished(long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        activity.setSignupStartAt(now.minusDays(4));
        activity.setSignupEndAt(now.minusDays(3));
        activity.setStartAt(now.minusDays(2));
        activity.setEndAt(now.minusDays(1));
        activityMapper.updateById(activity);
    }

    private long register(String prefix, String name) {
        return authService.register(new UserRegisterDTO(unique(prefix), name, "Password123"));
    }

    protected String unique(String prefix) {
        return prefix + System.nanoTime();
    }
}
