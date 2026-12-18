package edu.fjut.clubactivity.notification.controller;
import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.notification.service.NotificationService;
import edu.fjut.clubactivity.notification.vo.NotificationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
/** 本人消息接口，用户 ID 统一取自登录态，不接受客户端指定接收人。 */
@Validated
@RestController
@RequestMapping("/api/me/notifications")
@Tag(name = "本人-站内消息")
@SecurityRequirement(name = "satoken")
public class NotificationController {
    private final NotificationService messages;
    public NotificationController(NotificationService messages) { this.messages = messages; }
    /** 分页查看本人消息；readStatus 省略表示全部，仅接受 READ 或 UNREAD 筛选。 */
    @GetMapping
    @Operation(summary = "分页查看本人消息")
    public Result<PageResult<NotificationVO>> list(@Valid @ModelAttribute PageQuery page,
            @RequestParam(required = false) String readStatus) {
        return Result.success(messages.list(StpUtil.getLoginIdAsLong(), page, readStatus));
    }
    /** 查询本人未读总数，不受消息列表的分页及筛选影响。 */
    @GetMapping("/unread-count")
    @Operation(summary = "本人未读消息数")
    public Result<Map<String, Long>> unreadCount() {
        return Result.success(Map.of("count", messages.unreadCount(StpUtil.getLoginIdAsLong())));
    }
    /** 标记本人指定消息已读；他人消息与不存在的消息均按不存在处理。 */
    @PatchMapping("/{id}/read")
    @Operation(summary = "本人单条消息已读")
    public Result<Void> markRead(@PathVariable @Positive long id) {
        messages.markRead(StpUtil.getLoginIdAsLong(), id);
        return Result.success();
    }
    /** 将本人当前全部未读消息标记为已读，重复调用不产生额外业务记录。 */
    @PatchMapping("/read-all")
    @Operation(summary = "本人全部消息已读")
    public Result<Void> markAllRead() {
        messages.markAllRead(StpUtil.getLoginIdAsLong());
        return Result.success();
    }
}
