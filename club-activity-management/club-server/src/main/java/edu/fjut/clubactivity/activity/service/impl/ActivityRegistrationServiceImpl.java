package edu.fjut.clubactivity.activity.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.entity.ActivityReview;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.enums.RegistrationStatus;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityReviewMapper;
import edu.fjut.clubactivity.activity.service.ActivityRegistrationService;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.ActivityRegistrationVO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ActivityRegistrationServiceImpl implements ActivityRegistrationService {

    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityMapper activityMapper;
    private final UserMapper userMapper;
    private final ActivityService activityService;
    private final ClubService clubService;
    private final ActivityReviewMapper reviewMapper;
    private final Clock businessClock;

    public ActivityRegistrationServiceImpl(ActivityRegistrationMapper registrationMapper,
                                       ActivityMapper activityMapper,
                                       UserMapper userMapper,
                                       ActivityService activityService,
                                       ClubService clubService,
                                       ActivityReviewMapper reviewMapper,
                                       Clock businessClock) {
        this.registrationMapper = registrationMapper;
        this.activityMapper = activityMapper;
        this.userMapper = userMapper;
        this.activityService = activityService;
        this.clubService = clubService;
        this.reviewMapper = reviewMapper;
        this.businessClock = businessClock;
    }

    /**
     * 学生报名活动。
     * 先锁活动行再检查容量，避免并发报名超卖；已取消的旧记录复用同一行，防止一人多条记录，
     * 复用更新带原状态条件，状态已变化时要求刷新重试。
     */
    @Transactional
    @Override
    public long register(long activityId, long userId) {
        Activity activity = activityMapper.selectForUpdate(activityId);
        if (activity == null) throw BusinessException.notFound("活动不存在");
        if (!ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())) {
            throw BusinessException.badRequest("活动尚未通过审核");
        }
        LocalDateTime now = LocalDateTime.now(businessClock);
        if (now.isBefore(activity.getSignupStartAt()) || now.isAfter(activity.getSignupEndAt())) {
            throw BusinessException.badRequest("当前不在报名时间内");
        }

        ActivityRegistration existing = registrationMapper.selectOne(
                Wrappers.<ActivityRegistration>lambdaQuery()
                        .eq(ActivityRegistration::getActivityId, activityId)
                        .eq(ActivityRegistration::getUserId, userId));
        if (existing != null && !RegistrationStatus.CANCELLED.code().equals(existing.getStatus())) {
            throw BusinessException.badRequest("不能重复报名同一活动");
        }

        Long activeCount = registrationMapper.selectCount(Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId)
                .in(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code(), RegistrationStatus.CHECKED_IN.code()));
        if (activeCount >= activity.getCapacity()) {
            throw BusinessException.badRequest("活动报名人数已满");
        }

        if (existing == null) {
            existing = new ActivityRegistration();
            existing.setActivityId(activityId);
            existing.setUserId(userId);
            existing.setRegisteredAt(now);
            existing.setStatus(RegistrationStatus.REGISTERED.code());
            try {
                registrationMapper.insert(existing);
            } catch (DuplicateKeyException conflict) {
                throw BusinessException.badRequest("不能重复报名同一活动");
            }
        } else {
            int updated = registrationMapper.update(null, Wrappers.<ActivityRegistration>lambdaUpdate()
                    .set(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code())
                    .set(ActivityRegistration::getRegisteredAt, now)
                    .set(ActivityRegistration::getCancelledAt, null)
                    .eq(ActivityRegistration::getId, existing.getId())
                    .eq(ActivityRegistration::getStatus, RegistrationStatus.CANCELLED.code()));
            if (updated == 0) throw BusinessException.badRequest("报名状态已经变化，请刷新后重试");
        }
        return existing.getId();
    }

    /** 取消本人有效报名；先锁活动行再锁报名行，与签到、报名保持一致的加锁顺序。 */
    @Transactional
    @Override
    public void cancel(long registrationId, long userId) {
        ActivityRegistration registration = requireRegistration(registrationId);
        activityMapper.selectForUpdate(registration.getActivityId());
        registration = registrationMapper.selectForUpdate(registrationId);
        if (!Long.valueOf(userId).equals(registration.getUserId())) {
            throw BusinessException.forbidden("只能取消自己的报名");
        }
        if (!RegistrationStatus.REGISTERED.code().equals(registration.getStatus())) {
            throw BusinessException.badRequest("当前报名状态不能取消");
        }
        Activity activity = activityService.requireActivity(registration.getActivityId());
        if (LocalDateTime.now(businessClock).isAfter(activity.getSignupEndAt())) {
            throw BusinessException.badRequest("报名截止后不能取消");
        }
        int updated = registrationMapper.update(null, Wrappers.<ActivityRegistration>lambdaUpdate()
                .set(ActivityRegistration::getStatus, RegistrationStatus.CANCELLED.code())
                .set(ActivityRegistration::getCancelledAt, LocalDateTime.now(businessClock))
                .eq(ActivityRegistration::getId, registrationId)
                .eq(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code()));
        if (updated == 0) throw BusinessException.badRequest("报名状态已经变化，请刷新后重试");
    }

    /** 分页查询用户的全部报名记录（含已取消），按报名时间倒序。 */
    @Override
    public PageResult<ActivityRegistrationVO> listForUser(long userId, PageQuery page) {
        var query = Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getUserId, userId)
                .orderByDesc(ActivityRegistration::getRegisteredAt).orderByDesc(ActivityRegistration::getId);
        return toResponses(PageResult.from(registrationMapper.selectPage(page.toPage(), query)));
    }

    /** 负责人查看本社团活动的报名名单（排除已取消），供签到操作使用。 */
    @Override
    public PageResult<ActivityRegistrationVO> listForActivity(long activityId, long leaderId, PageQuery page, String keyword) {
        Activity activity = activityService.requireActivity(activityId);
        clubService.requireLeader(activity.getClubId(), leaderId);
        var query = Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId)
                .ne(ActivityRegistration::getStatus, RegistrationStatus.CANCELLED.code())
                .orderByAsc(ActivityRegistration::getRegisteredAt).orderByAsc(ActivityRegistration::getId);
        if (StringUtils.hasText(keyword)) {
            // 先限定活动及有效报名，再用绑定参数的子查询找人；不能先分页再筛用户。
            query.exists("select 1 from sys_user u where u.id = activity_registration.user_id"
                    + " and (u.student_no like {0} or u.real_name like {0})", "%" + keyword.trim() + "%");
        }
        return toResponses(PageResult.from(registrationMapper.selectPage(page.toPage(), query)));
    }

    /** 按主键取报名记录，不存在时抛出业务异常。 */
    @Override
    public ActivityRegistration requireRegistration(long registrationId) {
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null) {
            throw BusinessException.notFound("报名记录不存在");
        }
        return registration;
    }

    private PageResult<ActivityRegistrationVO> toResponses(PageResult<ActivityRegistration> page) {
        // canReview 由当前状态、活动结束时间与是否已评价实时推导，不落库。
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        var activityIds = page.records().stream().map(ActivityRegistration::getActivityId).distinct().toList();
        var userIds = page.records().stream().map(ActivityRegistration::getUserId).distinct().toList();
        Map<Long, Activity> activities = activityMapper.selectByIds(activityIds).stream()
                .collect(Collectors.toMap(Activity::getId, Function.identity()));
        Map<Long, User> users = userMapper.selectByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Set<String> reviewed = reviewMapper.selectList(Wrappers.<ActivityReview>lambdaQuery()
                        .in(ActivityReview::getActivityId, activityIds).in(ActivityReview::getUserId, userIds))
                .stream().map(review -> review.getActivityId() + ":" + review.getUserId()).collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now(businessClock);
        return page.map(registration -> {
            Activity activity = activities.get(registration.getActivityId());
            User user = users.get(registration.getUserId());
            boolean canReview = RegistrationStatus.CHECKED_IN.code().equals(registration.getStatus())
                    && ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())
                    && now.isAfter(activity.getEndAt())
                    && !reviewed.contains(activity.getId() + ":" + user.getId());
            return new ActivityRegistrationVO(
                    registration.getId(), activity.getId(), activity.getTitle(),
                    user.getId(), user.getStudentNo(), user.getRealName(),
                    registration.getStatus(), registration.getRegisteredAt(),
                    activity.getSignupEndAt().atZone(businessClock.getZone()).toInstant().toEpochMilli(),
                    activity.getEndAt(), canReview,
                    activity.getAuditStatus(), activity.getCancelReason(), activity.getCancelledAt());
        });
    }
}
