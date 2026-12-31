package edu.fjut.clubactivity.activity.controller;

import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.activity.enums.AttachmentCategory;
import edu.fjut.clubactivity.activity.service.ActivityAttachmentService;
import edu.fjut.clubactivity.activity.vo.ActivityAttachmentVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.enums.RoleCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "活动资料")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/activities/{activityId}/attachments")
public class ActivityAttachmentController {
    private final ActivityAttachmentService attachments;

    public ActivityAttachmentController(ActivityAttachmentService attachments) {
        this.attachments = attachments;
    }

    @GetMapping
    @Operation(summary = "分页查看活动资料")
    public Result<PageResult<ActivityAttachmentVO>> list(@PathVariable @Positive long activityId, @Valid PageQuery page) {
        return Result.success(attachments.list(activityId, StpUtil.getLoginIdAsLong(), page));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "下载本场活动的资料")
    public ResponseEntity<Resource> download(@PathVariable @Positive long activityId, @PathVariable @Positive long id) {
        var file = attachments.download(activityId, id, StpUtil.getLoginIdAsLong());
        var disposition = ContentDisposition.attachment().filename(file.originalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore()).body(file.resource());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "负责人上传策划书、总结或照片")
    public Result<Void> upload(@PathVariable @Positive long activityId, @RequestParam AttachmentCategory category,
                               @RequestParam MultipartFile file) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        attachments.upload(activityId, StpUtil.getLoginIdAsLong(), category, file);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "负责人移除允许修改的活动资料")
    public Result<Void> remove(@PathVariable @Positive long activityId, @PathVariable @Positive long id) {
        StpUtil.checkRole(RoleCode.LEADER.code());
        attachments.remove(activityId, id, StpUtil.getLoginIdAsLong());
        return Result.success();
    }
}
