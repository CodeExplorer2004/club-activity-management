package edu.fjut.clubactivity.activity.service.impl;

import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.entity.ActivityAttachment;
import edu.fjut.clubactivity.activity.enums.ActivityAuditStatus;
import edu.fjut.clubactivity.activity.enums.AttachmentCategory;
import edu.fjut.clubactivity.activity.mapper.ActivityAttachmentMapper;
import edu.fjut.clubactivity.activity.service.ActivityAttachmentService;
import edu.fjut.clubactivity.activity.service.ActivityService;
import edu.fjut.clubactivity.activity.vo.ActivityAttachmentVO;
import edu.fjut.clubactivity.club.service.ClubService;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.LocalUploads;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.service.UserRoleService;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ActivityAttachmentServiceImpl implements ActivityAttachmentService {
    private final ActivityAttachmentMapper attachments;
    private final ActivityService activities;
    private final ClubService clubs;
    private final UserRoleService roles;
    private final Clock clock;
    private final Path directory;

    public ActivityAttachmentServiceImpl(ActivityAttachmentMapper attachments, ActivityService activities,
            ClubService clubs, UserRoleService roles, Clock clock,
            @Value("${club.upload.attachment-dir}") String directory, @Value("${club.upload.image-dir}") String publicImages) {
        this.attachments = attachments;
        this.activities = activities;
        this.clubs = clubs;
        this.roles = roles;
        this.clock = clock;
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        if (this.directory.startsWith(Path.of(publicImages).toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("活动资料不能存放在公开图片目录下");
        }
    }

    @Override
    public PageResult<ActivityAttachmentVO> list(long activityId, long userId, PageQuery page) {
        requireReader(activityId, userId);
        return PageResult.from(attachments.list(page.toPage(), activityId));
    }

    @Override
    public Download download(long activityId, long id, long userId) {
        requireReader(activityId, userId);
        ActivityAttachment file = requireAttachment(activityId, id);
        var resource = new FileSystemResource(directory.resolve(file.getStorageKey()));
        if (!resource.isReadable()) throw BusinessException.notFound("资料文件不存在或无法读取");
        return new Download(file.getOriginalName(), resource);
    }

    @Override
    @Transactional
    public void upload(long activityId, long userId, AttachmentCategory category, MultipartFile file) {
        Activity activity = activities.lockForLeader(activityId, userId);
        requireEditable(activity, category);
        if (file.isEmpty() || file.getSize() > 10 * 1024 * 1024) {
            throw BusinessException.badRequest("请选择非空且不超过10MB的活动资料");
        }
        byte[] bytes = LocalUploads.read(file, category == AttachmentCategory.PHOTO);
        ActivityAttachment item = new ActivityAttachment();
        item.setActivityId(activityId);
        item.setCategory(category);
        item.setOriginalName(file.getOriginalFilename());
        item.setStorageKey(UUID.randomUUID().toString());
        item.setSizeBytes(file.getSize());
        item.setUploaderId(userId);
        item.setUploadedAt(LocalDateTime.now(clock));
        LocalUploads.save(directory.resolve(item.getStorageKey()), bytes);
        attachments.insert(item);
    }

    @Override
    @Transactional
    public void remove(long activityId, long id, long userId) {
        Activity activity = activities.lockForLeader(activityId, userId);
        ActivityAttachment item = requireAttachment(activityId, id);
        requireEditable(activity, item.getCategory());
        if (attachments.deleteById(id) == 0) throw BusinessException.notFound("资料已移除");
        LocalUploads.removeAfterCommit(directory.resolve(item.getStorageKey()));
    }

    private void requireReader(long activityId, long userId) {
        Activity activity = activities.requireActivity(activityId);
        if (roles.hasRole(userId, RoleCode.ADMIN) && !ActivityAuditStatus.DRAFT.code().equals(activity.getAuditStatus())) return;
        if (!roles.hasRole(userId, RoleCode.LEADER)) throw BusinessException.forbidden("无权查看活动资料");
        clubs.requireLeader(activity.getClubId(), userId);
    }

    private ActivityAttachment requireAttachment(long activityId, long id) {
        ActivityAttachment item = attachments.selectById(id);
        if (item == null || item.getActivityId() != activityId) throw BusinessException.notFound("活动资料不存在");
        return item;
    }

    private void requireEditable(Activity activity, AttachmentCategory category) {
        String status = activity.getAuditStatus();
        if (category == AttachmentCategory.PLAN) {
            if (ActivityAuditStatus.DRAFT.code().equals(status) || ActivityAuditStatus.REJECTED.code().equals(status)) return;
            throw BusinessException.badRequest("只有草稿或已驳回的活动可以修改策划书");
        }
        if (!ActivityAuditStatus.APPROVED.code().equals(status) || !LocalDateTime.now(clock).isAfter(activity.getEndAt())) {
            throw BusinessException.badRequest("仅已通过且已结束的活动可以修改总结和照片");
        }
    }
}
