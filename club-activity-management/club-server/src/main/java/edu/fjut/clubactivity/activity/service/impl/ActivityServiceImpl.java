package edu.fjut.clubactivity.activity.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityAudit;
import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.enums.ActivityPhase;
import edu.fjut.clubactivity.activity.enums.RegistrationStatus;
import edu.fjut.clubactivity.activity.mapper.ActivityAuditMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityMapper;
import edu.fjut.clubactivity.activity.mapper.ActivityRegistrationMapper;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.ActivityVO;
import edu.fjut.clubactivity.activity.vo.AdminActivityRecordVO;
import edu.fjut.clubactivity.activity.vo.ActivityAuditVO;
import edu.fjut.clubactivity.activity.vo.MyActivityVO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.service.UserRoleService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import edu.fjut.clubactivity.notification.service.NotificationService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ActivityServiceImpl implements ActivityService {
    private final ActivityRegistrationMapper registrations;

    private final ActivityMapper activityMapper;
    private final ActivityAuditMapper auditMapper;
    private final ClubMapper clubMapper;
    private final ClubService clubService;
    private final Clock businessClock;
    private final UserRoleService userRoleService;
    private final NotificationService notifications;

    public ActivityServiceImpl(ActivityMapper activityMapper,
                           ActivityAuditMapper auditMapper,
                           ClubMapper clubMapper,
                           ClubService clubService,
                               Clock businessClock, UserRoleService userRoleService, ActivityRegistrationMapper registrations, NotificationService notifications) {
        this.notifications = notifications;
        this.activityMapper = activityMapper;
        this.auditMapper = auditMapper;
        this.clubMapper = clubMapper;
        this.clubService = clubService;
        this.businessClock = businessClock;
        this.userRoleService = userRoleService;
        this.registrations = registrations;
    }

    /** 负责人创建草稿活动；先校验社团归属与报名/活动时间先后顺序。 */
    @Transactional
    @Override
    public long create(long leaderId, ActivityAddDTO request) {
        clubService.requireLeaderForUpdate(request.clubId(), leaderId);
        validateTimeOrder(request);

        Activity activity = new Activity();
        activity.setClubId(request.clubId());
        activity.setTitle(request.title().trim());
        activity.setDescription(request.description().trim());
        activity.setLocation(request.location().trim());
        activity.setCapacity(request.capacity());
        activity.setSignupStartAt(request.signupStartAt());
        activity.setSignupEndAt(request.signupEndAt());
        activity.setStartAt(request.startAt());
        activity.setEndAt(request.endAt());
        activity.setAuditStatus(ActivityAuditStatus.DRAFT.code());
        activity.setCreatedBy(leaderId);
        activity.setUpdatedAt(LocalDateTime.now(businessClock));
        activityMapper.insert(activity);
        return activity.getId();
    }

    /** 负责人修改草稿或已驳回的活动；以状态条件更新，并发提交或审核时拒绝并提示刷新。 */
    @Transactional
    @Override
    public void update(long activityId, long leaderId, ActivityAddDTO request) {
        Activity activity = lockForLeader(activityId, leaderId);
        if (!ActivityAuditStatus.DRAFT.code().equals(activity.getAuditStatus())
                && !ActivityAuditStatus.REJECTED.code().equals(activity.getAuditStatus())) {
            throw BusinessException.badRequest("只有草稿或已驳回活动可以修改");
        }
        if (!Objects.equals(activity.getClubId(), request.clubId())) {
            throw BusinessException.badRequest("活动不能转移到其他社团");
        }
        validateTimeOrder(request);

        int updated = activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .set(Activity::getTitle, request.title().trim())
                .set(Activity::getDescription, request.description().trim())
                .set(Activity::getLocation, request.location().trim())
                .set(Activity::getCapacity, request.capacity())
                .set(Activity::getSignupStartAt, request.signupStartAt())
                .set(Activity::getSignupEndAt, request.signupEndAt())
                .set(Activity::getStartAt, request.startAt())
                .set(Activity::getEndAt, request.endAt())
                .set(Activity::getUpdatedAt, LocalDateTime.now(businessClock))
                .eq(Activity::getId, activityId)
                .in(Activity::getAuditStatus, ActivityAuditStatus.DRAFT.code(), ActivityAuditStatus.REJECTED.code()));
        if (updated == 0) {
            throw BusinessException.badRequest("活动状态已经变化，请刷新后重试");
        }
    }

    /** 负责人提交草稿或已驳回活动进入审核队列；清空上一次驳回理由。 */
    @Transactional
    @Override
    public void submit(long activityId, long leaderId) {
        Activity activity = lockForLeader(activityId, leaderId);
        if (!ActivityAuditStatus.DRAFT.code().equals(activity.getAuditStatus())
                && !ActivityAuditStatus.REJECTED.code().equals(activity.getAuditStatus())) {
            throw BusinessException.badRequest("只有草稿或已驳回活动可以提交");
        }
        int updated = activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .set(Activity::getAuditStatus, ActivityAuditStatus.PENDING.code())
                .set(Activity::getRejectReason, null)
                .set(Activity::getUpdatedAt, LocalDateTime.now(businessClock))
                .eq(Activity::getId, activityId)
                .in(Activity::getAuditStatus, ActivityAuditStatus.DRAFT.code(), ActivityAuditStatus.REJECTED.code()));
        if (updated == 0) {
            throw BusinessException.badRequest("活动状态已经变化，请刷新后重试");
        }
    }

    /** 负责人取消尚未开始的活动并记录原因；锁活动行后同步把有效报名置为已取消，保证报名与活动状态一致。 */
    @Transactional
    @Override
    public void cancel(long activityId, long leaderId, String reason) {
        Activity activity = lockForLeader(activityId, leaderId);
        LocalDateTime now = LocalDateTime.now(businessClock);
        if (!List.of(ActivityAuditStatus.PENDING.code(), ActivityAuditStatus.APPROVED.code()).contains(activity.getAuditStatus())
                || !now.isBefore(activity.getStartAt())) {
            throw BusinessException.badRequest("只能取消尚未开始的待审核或已通过活动");
        }
        List<Long> recipients = registrations.selectList(Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId)
                .in(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code(), RegistrationStatus.CHECKED_IN.code()).last("for update"))
                .stream().map(ActivityRegistration::getUserId).toList();
        activity.setAuditStatus(ActivityAuditStatus.CANCELLED.code());
        activity.setCancelReason(reason.trim());
        activity.setCancelledAt(now);
        activity.setUpdatedAt(now);
        activityMapper.updateById(activity);
        registrations.update(null, Wrappers.<ActivityRegistration>lambdaUpdate().eq(ActivityRegistration::getActivityId, activityId)
                .in(ActivityRegistration::getStatus, RegistrationStatus.REGISTERED.code(), RegistrationStatus.CHECKED_IN.code())
                .set(ActivityRegistration::getStatus, RegistrationStatus.CANCELLED.code()).set(ActivityRegistration::getCancelledAt, now));
        notifications.send(recipients, "ACTIVITY_CANCELLED", "活动已取消", "活动：" + activity.getTitle() + "，取消原因：" + reason.trim());
    }

    /** 负责人把待审核活动撤回为草稿，以便继续修改。 */
    @Transactional
    @Override
    public void withdraw(long activityId, long leaderId) {
        Activity activity = lockForLeader(activityId, leaderId);
        if (!ActivityAuditStatus.PENDING.code().equals(activity.getAuditStatus())) {
            throw BusinessException.badRequest("只有待审核活动可以撤回，请刷新状态");
        }
        int updated = activityMapper.update(null, Wrappers.<Activity>lambdaUpdate().eq(Activity::getId, activityId)
                .eq(Activity::getAuditStatus, ActivityAuditStatus.PENDING.code())
                .set(Activity::getAuditStatus, ActivityAuditStatus.DRAFT.code())
                .set(Activity::getUpdatedAt, LocalDateTime.now(businessClock)));
        if (updated == 0) throw BusinessException.badRequest("只有待审核活动可以撤回，请刷新状态");
    }

    /** 管理员审核待审核活动；锁活动行并用状态条件更新防止两个管理员重复处理，同时写入审核流水。 */
    @Transactional
    @Override
    public void decide(long activityId, long adminId, ActivityAuditDTO request) {
        if (!userRoleService.hasRole(adminId, RoleCode.ADMIN)) {
            throw BusinessException.forbidden("只有管理员可以审核活动");
        }
        Activity original = requireActivity(activityId);
        Club club = clubMapper.selectForUpdate(original.getClubId());
        if (request.decision() == AuditDecision.APPROVE && !ClubStatus.ACTIVE.code().equals(club.getStatus())) {
            throw BusinessException.badRequest("停用社团的活动不能审核通过");
        }
        Activity activity = activityMapper.selectForUpdate(activityId);
        if (activity == null) throw BusinessException.notFound("活动不存在");
        if (!ActivityAuditStatus.PENDING.code().equals(activity.getAuditStatus())) {
            throw BusinessException.badRequest("只有待审核活动可以审批");
        }
        if (request.decision() == AuditDecision.REJECT
                && (request.reason() == null || request.reason().isBlank())) {
            throw BusinessException.badRequest("驳回活动时必须填写理由");
        }

        String nextStatus = request.decision() == AuditDecision.APPROVE ? ActivityAuditStatus.APPROVED.code() : ActivityAuditStatus.REJECTED.code();
        int updated = activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .set(Activity::getAuditStatus, nextStatus)
                .set(Activity::getRejectReason,
                        request.decision() == AuditDecision.REJECT ? request.reason().trim() : null)
                .set(Activity::getUpdatedAt, LocalDateTime.now(businessClock))
                .eq(Activity::getId, activityId)
                .eq(Activity::getAuditStatus, ActivityAuditStatus.PENDING.code()));
        if (updated == 0) {
            throw BusinessException.badRequest("活动已经被其他管理员处理");
        }

        ActivityAudit audit = new ActivityAudit();
        audit.setActivityId(activityId);
        audit.setAuditorId(adminId);
        audit.setDecision(request.decision().code());
        audit.setReason(request.reason() == null ? null : request.reason().trim());
        auditMapper.insert(audit);
        boolean approved = request.decision() == AuditDecision.APPROVE;
        notifications.send(List.of(club.getLeaderUserId()), approved ? "ACTIVITY_APPROVED" : "ACTIVITY_REJECTED",
                approved ? "活动审核已通过" : "活动审核已驳回",
                "活动：" + activity.getTitle() + (approved ? "，审核已通过。" : "，驳回原因：" + request.reason().trim()));
    }

    /** 公开分页查询已通过审核的活动；阶段过滤在查询前完成，保证分页总数与筛选结果一致。 */
    @Override
    public PageResult<ActivityVO> listPublished(PageQuery page, String phase, String keyword) {
        LocalDateTime now = LocalDateTime.now(businessClock);
        var query = Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code());
        filterPhase(query, phase, now);
        if (StringUtils.hasText(keyword)) {
            // 标题和主办社团的 OR 必须分组，不能越过外层审核状态及阶段限制；关键词始终参数绑定。
            query.and(match -> match.like(Activity::getTitle, keyword.trim()).or()
                    .exists("select 1 from club_info c where c.id = activity_info.club_id and c.club_name like {0}",
                            "%" + keyword.trim() + "%"));
        }
        query.orderByAsc(Activity::getStartAt).orderByAsc(Activity::getId);
        return toResponses(PageResult.from(activityMapper.selectPage(page.toPage(), query)), now);
    }

    /** 负责人分页查询本社团活动（含草稿、驳回等全部状态）；通过存在的子查询限定只返回自己负责的社团。 */
    @Override
    public PageResult<ActivityVO> listForLeader(long leaderId, PageQuery page, String phase) {
        LocalDateTime now = LocalDateTime.now(businessClock);
        var query = Wrappers.<Activity>lambdaQuery()
                .apply("exists (select 1 from club_info c where c.id = activity_info.club_id"
                        + " and c.leader_user_id = {0} and c.status = {1})", leaderId, ClubStatus.ACTIVE.code());
        filterPhase(query, phase, now);
        query.orderByDesc(Activity::getCreatedAt).orderByDesc(Activity::getId);
        return toResponses(PageResult.from(activityMapper.selectPage(page.toPage(), query)), now);
    }

    /** 管理员分页查询待审核活动，按提交/创建时间正序处理。 */
    @Override
    public PageResult<ActivityVO> listPending(PageQuery page) {
        var query = Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getAuditStatus, ActivityAuditStatus.PENDING.code())
                .orderByAsc(Activity::getCreatedAt).orderByAsc(Activity::getId);
        return toResponses(PageResult.from(activityMapper.selectPage(page.toPage(), query)), LocalDateTime.now(businessClock));
    }

    /** 查询条件与处理时间排序在数据库分页前执行，不逐行加载审核记录。 */
    @Override
    public PageResult<AdminActivityRecordVO> listProcessed(PageQuery page, String status, String keyword) {
        if (!List.of("ALL", "APPROVED", "REJECTED", "CANCELLED").contains(status)) {
            throw BusinessException.badRequest("处理状态不正确");
        }
        String trimmed = keyword == null ? "" : keyword.trim();
        return PageResult.from(activityMapper.selectProcessed(page.toPage(), status, trimmed, "%" + trimmed + "%"));
    }

    /** 管理查询不依赖社团启用状态，允许回查当前已转为草稿或待审的活动。 */
    @Override
    public ActivityVO detailForAdmin(long activityId) {
        Activity activity = requireActivity(activityId);
        return toResponse(activity, clubMapper.selectById(activity.getClubId()), LocalDateTime.now(businessClock));
    }

    /** 只返回已有的通过/驳回记录，审核人姓名按当前用户资料关联。 */
    @Override
    public PageResult<ActivityAuditVO> listAudits(long activityId, PageQuery page) {
        requireActivity(activityId);
        return PageResult.from(auditMapper.selectHistory(page.toPage(), activityId));
    }

    /** 公开查看活动详情；只对已通过审核的活动返回数据，其他状态按不存在处理。 */
    @Override
    public ActivityVO detailPublished(long activityId) {
        Activity activity = requireActivity(activityId);
        if (!ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())) {
            throw BusinessException.notFound("活动不存在或尚未发布");
        }
        return toResponse(activity, clubMapper.selectById(activity.getClubId()), LocalDateTime.now(businessClock));
    }

    /** 以本人报名记录作为查看凭据，不放宽公开详情对活动状态的限制。 */
    @Transactional(readOnly = true)
    @Override
    public MyActivityVO detailForUser(long activityId, long userId) {
        ActivityRegistration registration = registrations.selectOne(Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId).eq(ActivityRegistration::getUserId, userId));
        if (registration == null) throw BusinessException.notFound("未找到本人的活动报名记录");
        Activity activity = requireActivity(activityId);
        return new MyActivityVO(toResponse(activity, clubMapper.selectById(activity.getClubId()), LocalDateTime.now(businessClock)),
                registration.getStatus(), registration.getRegisteredAt(), registration.getCancelledAt());
    }

    /** 负责人查看本社团活动详情；先校验社团归属，允许查看未发布状态。 */
    @Override
    public ActivityVO detailForLeader(long activityId, long leaderId) {
        Activity activity = requireActivity(activityId);
        clubService.requireLeader(activity.getClubId(), leaderId);
        return toResponse(activity, clubMapper.selectById(activity.getClubId()), LocalDateTime.now(businessClock));
    }

    private PageResult<ActivityVO> toResponses(PageResult<Activity> page, LocalDateTime now) {
        if (page.records().isEmpty()) return new PageResult<>(List.of(), page.total(), page.page(), page.size());
        var clubIds = page.records().stream().map(Activity::getClubId).distinct().toList();
        Map<Long, Club> clubs = clubMapper.selectByIds(clubIds).stream()
                .collect(Collectors.toMap(Club::getId, Function.identity()));
        return page.map(activity -> toResponse(activity, clubs.get(activity.getClubId()), now));
    }

    /** 阶段过滤必须发生在分页前，并与展示阶段的时间边界保持一致。 */
    private void filterPhase(LambdaQueryWrapper<Activity> query, String phase, LocalDateTime now) {
        switch (phase) {
            case "ALL" -> { }
            case "ACTIVE" -> query.ne(Activity::getAuditStatus, ActivityAuditStatus.CANCELLED.code()).ge(Activity::getEndAt, now);
            case "NOT_OPEN" -> query.eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code())
                    .gt(Activity::getSignupStartAt, now);
            case "REGISTRATION_OPEN" -> query.eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code())
                    .le(Activity::getSignupStartAt, now).ge(Activity::getSignupEndAt, now);
            case "WAITING_START" -> query.eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code())
                    .lt(Activity::getSignupEndAt, now).gt(Activity::getStartAt, now);
            case "IN_PROGRESS" -> query.eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code())
                    .le(Activity::getStartAt, now).ge(Activity::getEndAt, now);
            case "FINISHED" -> query.eq(Activity::getAuditStatus, ActivityAuditStatus.APPROVED.code())
                    .lt(Activity::getEndAt, now);
            default -> throw BusinessException.badRequest("活动阶段不正确");
        }
    }

    /** 按主键取活动，不存在时抛出业务异常。 */
    @Override
    public Activity requireActivity(long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw BusinessException.notFound("活动不存在");
        }
        return activity;
    }

    /** 社团先于活动加锁，与社团停用保持一致顺序。 */
    @Override
    public Activity lockForLeader(long activityId, long leaderId) {
        Activity original = requireActivity(activityId);
        clubService.requireLeaderForUpdate(original.getClubId(), leaderId);
        return activityMapper.selectForUpdate(activityId);
    }

    private void validateTimeOrder(ActivityAddDTO request) {
        boolean valid = request.signupStartAt().isBefore(request.signupEndAt())
                && request.signupEndAt().isBefore(request.startAt())
                && request.startAt().isBefore(request.endAt());
        if (!valid) {
            throw BusinessException.badRequest("活动时间顺序不正确");
        }
    }

    private ActivityVO toResponse(Activity activity, Club club, LocalDateTime now) {
        boolean canCancel = (ActivityAuditStatus.PENDING.code().equals(activity.getAuditStatus())
                || ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())) && now.isBefore(activity.getStartAt());
        return new ActivityVO(
                activity.getId(), activity.getClubId(), club.getClubName(),
                activity.getTitle(), activity.getDescription(), activity.getLocation(), activity.getCapacity(),
                activity.getSignupStartAt(), activity.getSignupEndAt(), activity.getStartAt(), activity.getEndAt(),
                activity.getAuditStatus(), calculatePhase(activity, now), activity.getRejectReason(), activity.getCancelReason(), activity.getCancelledAt(), canCancel);
    }

    private String calculatePhase(Activity activity, LocalDateTime now) {
        if (!ActivityAuditStatus.APPROVED.code().equals(activity.getAuditStatus())) {
            return activity.getAuditStatus();
        }
        if (now.isBefore(activity.getSignupStartAt())) {
            return ActivityPhase.NOT_OPEN.code();
        }
        if (!now.isAfter(activity.getSignupEndAt())) {
            return ActivityPhase.REGISTRATION_OPEN.code();
        }
        if (now.isBefore(activity.getStartAt())) {
            return ActivityPhase.WAITING_START.code();
        }
        if (!now.isAfter(activity.getEndAt())) {
            return ActivityPhase.IN_PROGRESS.code();
        }
        return ActivityPhase.FINISHED.code();
    }
}
