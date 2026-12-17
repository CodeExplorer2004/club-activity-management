package edu.fjut.clubactivity.dashboard.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.enums.RegistrationStatus;
import edu.fjut.clubactivity.activity.mapper.ActivityAttendanceMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityReviewMapper;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.dashboard.mapper.DashboardMapper;
import edu.fjut.clubactivity.dashboard.service.DashboardService;
import edu.fjut.clubactivity.dashboard.vo.DashboardVO;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final DashboardMapper dashboardMapper;
    private final UserMapper userMapper;
    private final ClubMapper clubMapper;
    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityAttendanceMapper attendanceMapper;
    private final ActivityReviewMapper reviewMapper;

    public DashboardServiceImpl(DashboardMapper dashboardMapper, UserMapper userMapper,
                            ClubMapper clubMapper,
                            ActivityMapper activityMapper,
                            ActivityRegistrationMapper registrationMapper,
                            ActivityAttendanceMapper attendanceMapper,
                            ActivityReviewMapper reviewMapper) {
        this.userMapper = userMapper;
        this.dashboardMapper = dashboardMapper;
        this.clubMapper = clubMapper;
        this.activityMapper = activityMapper;
        this.registrationMapper = registrationMapper;
        this.attendanceMapper = attendanceMapper;
        this.reviewMapper = reviewMapper;
    }

    /** 管理员总览统计；活动数只算审核通过的，报名数只算有效报名与已签到。 */
    @Override
    public DashboardVO adminSummary() {
        long clubCount = clubMapper.selectCount(Wrappers.<Club>lambdaQuery()
                .eq(Club::getStatus, ClubStatus.ACTIVE.code()));
        long activityCount = activityMapper.selectCount(Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code()));
        List<DashboardVO.ClubActivityCount> distribution = dashboardMapper.selectClubActivityCounts(
                ClubStatus.ACTIVE.code(), ActivityAuditStatus.APPROVED.code());

        long registrationCount = registrationMapper.selectCount(Wrappers.<ActivityRegistration>lambdaQuery()
                .in(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code(), RegistrationStatus.CHECKED_IN.code()));
        return new DashboardVO(
                userMapper.selectCount(null),
                clubCount,
                activityCount,
                registrationCount,
                attendanceMapper.selectCount(null),
                reviewMapper.selectCount(null),
                distribution);
    }
}
