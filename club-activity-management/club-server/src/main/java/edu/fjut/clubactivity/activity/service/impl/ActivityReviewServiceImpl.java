package edu.fjut.clubactivity.activity.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityAttendance;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.entity.ActivityReview;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.enums.RegistrationStatus;
import edu.fjut.clubactivity.activity.mapper.ActivityAttendanceMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityReviewMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.service.ActivityReviewService;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.activity.vo.ActivityReviewVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityReviewServiceImpl implements ActivityReviewService {

    private final ActivityReviewMapper reviewMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityAttendanceMapper attendanceMapper;
    private final ActivityService activityService;
    private final Clock businessClock;
    private final ActivityMapper activities;

    public ActivityReviewServiceImpl(ActivityReviewMapper reviewMapper,
                                 ActivityRegistrationMapper registrationMapper,
                                 ActivityAttendanceMapper attendanceMapper,
                                 ActivityService activityService,
                                 Clock businessClock, ActivityMapper activities) {
        this.reviewMapper = reviewMapper;
        this.registrationMapper = registrationMapper;
        this.attendanceMapper = attendanceMapper;
        this.activityService = activityService;
        this.businessClock = businessClock;
        this.activities = activities;
    }

    @Override
    public PageResult<ActivityReviewVO> listForUser(long userId, PageQuery page) {
        return toResponses(PageResult.from(reviewMapper.selectPage(page.toPage(), Wrappers.<ActivityReview>lambdaQuery()
                .eq(ActivityReview::getUserId, userId).orderByDesc(ActivityReview::getCreatedAt).orderByDesc(ActivityReview::getId))));
    }

    private PageResult<ActivityReviewVO> toResponses(PageResult<ActivityReview> page) {
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        var activityMap = activities.selectByIds(page.records().stream().map(ActivityReview::getActivityId).distinct().toList())
                .stream().collect(Collectors.toMap(Activity::getId, Function.identity()));
        return page.map(review -> new ActivityReviewVO(review.getId(), review.getActivityId(), activityMap.get(review.getActivityId()).getTitle(),
                review.getScore(), review.getReviewContent(), review.getCreatedAt()));
    }

    @Transactional
    @Override
    public long review(long activityId, long userId, int score, String content) {
        if (score < 1 || score > 5) {
            throw BusinessException.badRequest("评分必须在1到5之间");
        }
        Activity activity = activityService.requireActivity(activityId);
        if (!ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())
                || !LocalDateTime.now(businessClock).isAfter(activity.getEndAt())) {
            throw BusinessException.badRequest("只能在已结束活动上提交评价");
        }
        ActivityRegistration registration = registrationMapper.selectOne(
                Wrappers.<ActivityRegistration>lambdaQuery()
                        .eq(ActivityRegistration::getActivityId, activityId)
                        .eq(ActivityRegistration::getUserId, userId));
        if (registration == null || !RegistrationStatus.CHECKED_IN.code().equals(registration.getStatus())) {
            throw BusinessException.badRequest("只有已签到学生可以评价");
        }
        Long attendanceCount = attendanceMapper.selectCount(Wrappers.<ActivityAttendance>lambdaQuery()
                .eq(ActivityAttendance::getRegistrationId, registration.getId()));
        if (attendanceCount == 0) {
            throw BusinessException.badRequest("只有已签到学生可以评价");
        }
        Long reviewCount = reviewMapper.selectCount(Wrappers.<ActivityReview>lambdaQuery()
                .eq(ActivityReview::getActivityId, activityId)
                .eq(ActivityReview::getUserId, userId));
        if (reviewCount > 0) {
            throw BusinessException.badRequest("不能重复评价同一活动");
        }

        ActivityReview review = new ActivityReview();
        review.setActivityId(activityId);
        review.setUserId(userId);
        review.setScore(score);
        review.setReviewContent(content == null ? null : content.trim());
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException conflict) {
            throw BusinessException.badRequest("不能重复评价同一活动");
        }
        return review.getId();
    }
}
