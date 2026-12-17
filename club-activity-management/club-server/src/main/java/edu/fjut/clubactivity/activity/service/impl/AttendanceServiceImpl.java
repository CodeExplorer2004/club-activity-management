package edu.fjut.clubactivity.activity.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityAttendance;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.enums.RegistrationStatus;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.mapper.ActivityAttendanceMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.activity.service.ActivityRegistrationService;
import edu.fjut.clubactivity.activity.service.AttendanceService;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceServiceImpl implements AttendanceService {

    private final ActivityAttendanceMapper attendanceMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityRegistrationService registrationService;
    private final ClubService clubService;
    private final Clock businessClock;
    private final ActivityMapper activityMapper;

    public AttendanceServiceImpl(ActivityAttendanceMapper attendanceMapper,
                             ActivityRegistrationMapper registrationMapper,
                             ActivityRegistrationService registrationService,
                             ClubService clubService,
                             Clock businessClock, ActivityMapper activityMapper) {
        this.attendanceMapper = attendanceMapper;
        this.registrationMapper = registrationMapper;
        this.registrationService = registrationService;
        this.clubService = clubService;
        this.businessClock = businessClock;
        this.activityMapper = activityMapper;
    }

    /**
     * 为有效报名记录签到。
     * 先锁社团校验当前负责人，再锁活动和报名，以统一并发下的加锁顺序；只有审核通过且活动进行期间可签到，
     * 报名状态更新带原状态条件，影响行数为 0 说明状态已并发变化，回滚整个事务。
     */
    @Transactional
    @Override
    public void checkIn(long registrationId, long leaderId) {
        ActivityRegistration registration = registrationService.requireRegistration(registrationId);
        Activity original = activityMapper.selectById(registration.getActivityId());
        clubService.requireLeaderForUpdate(original.getClubId(), leaderId);
        Activity activity = activityMapper.selectForUpdate(registration.getActivityId());
        registration = registrationMapper.selectForUpdate(registrationId);
        if (!ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())) throw BusinessException.badRequest("只能为审核通过且未取消的活动签到");
        if (!RegistrationStatus.REGISTERED.code().equals(registration.getStatus())) {
            throw BusinessException.badRequest("只有有效报名记录可以签到");
        }
        LocalDateTime now = LocalDateTime.now(businessClock);
        if (now.isBefore(activity.getStartAt()) || now.isAfter(activity.getEndAt())) {
            throw BusinessException.badRequest("只能在活动进行期间签到");
        }
        Long existed = attendanceMapper.selectCount(Wrappers.<ActivityAttendance>lambdaQuery()
                .eq(ActivityAttendance::getRegistrationId, registrationId));
        if (existed > 0) {
            throw BusinessException.badRequest("该学生已经签到");
        }

        ActivityAttendance attendance = new ActivityAttendance();
        attendance.setRegistrationId(registrationId);
        attendance.setCheckedInBy(leaderId);
        attendanceMapper.insert(attendance);

        int updated = registrationMapper.update(null, Wrappers.<ActivityRegistration>lambdaUpdate()
                .set(ActivityRegistration::getStatus, RegistrationStatus.CHECKED_IN.code())
                .eq(ActivityRegistration::getId, registrationId)
                .eq(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code()));
        if (updated == 0) throw BusinessException.badRequest("报名状态已经变化，请刷新后重试");
    }
}
