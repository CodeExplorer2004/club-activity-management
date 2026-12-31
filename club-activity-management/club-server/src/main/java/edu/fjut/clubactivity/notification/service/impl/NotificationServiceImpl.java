package edu.fjut.clubactivity.notification.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.notification.entity.Notification;
import edu.fjut.clubactivity.notification.mapper.NotificationMapper;
import edu.fjut.clubactivity.notification.service.NotificationService;
import edu.fjut.clubactivity.notification.vo.NotificationVO;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
/** 消息业务实现：发送与业务结果同事务，读写查询始终限定接收人。 */
@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper messages;
    public NotificationServiceImpl(NotificationMapper messages) { this.messages = messages; }
    /** 强制加入已有业务事务，避免审批或取消回滚后仍留下成功通知。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void send(List<Long> users, String type, String title, String content) {
        if (!users.isEmpty()) messages.insertForUsers(users, type, title, content);
    }
    /** 先按本人和已读状态过滤再分页，创建时间相同时按 ID 保持稳定顺序。 */
    @Override
    public PageResult<NotificationVO> list(long userId, PageQuery page, String readStatus) {
        var query = Wrappers.<Notification>lambdaQuery().eq(Notification::getUserId, userId);
        if (readStatus != null) {
            if (!List.of("READ", "UNREAD").contains(readStatus)) throw BusinessException.badRequest("消息已读状态不正确");
            query.eq(Notification::getIsRead, "READ".equals(readStatus));
        }
        query.orderByDesc(Notification::getCreatedAt).orderByDesc(Notification::getId);
        return PageResult.from(messages.selectPage(page.toPage(), query)).map(message -> new NotificationVO(
                message.getId(), message.getType(), message.getTitle(), message.getContent(),
                Boolean.TRUE.equals(message.getIsRead()), message.getCreatedAt()));
    }
    /** 未读数使用独立全量计数，不从当前页记录推断。 */
    @Override
    public long unreadCount(long userId) {
        return messages.selectCount(Wrappers.<Notification>lambdaQuery().eq(Notification::getUserId, userId).eq(Notification::getIsRead, false));
    }
    /** 查询及更新都包含本人条件，已读消息重复标记仍成功。 */
    @Override
    public void markRead(long userId, long id) {
        if (messages.selectCount(Wrappers.<Notification>lambdaQuery().eq(Notification::getId, id).eq(Notification::getUserId, userId)) == 0) {
            throw BusinessException.notFound("消息不存在");
        }
        messages.update(null, Wrappers.<Notification>lambdaUpdate().eq(Notification::getId, id).eq(Notification::getUserId, userId)
                .set(Notification::getIsRead, true));
    }
    /** 一次更新本人全部未读记录，不影响其他账号。 */
    @Override
    public void markAllRead(long userId) {
        messages.update(null, Wrappers.<Notification>lambdaUpdate().eq(Notification::getUserId, userId).eq(Notification::getIsRead, false)
                .set(Notification::getIsRead, true));
    }
}
