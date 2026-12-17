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
@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper messages;
    public NotificationServiceImpl(NotificationMapper messages) { this.messages = messages; }
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void send(List<Long> users, String type, String title, String content) {
        if (!users.isEmpty()) messages.insertForUsers(users, type, title, content);
    }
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
    @Override
    public long unreadCount(long userId) {
        return messages.selectCount(Wrappers.<Notification>lambdaQuery().eq(Notification::getUserId, userId).eq(Notification::getIsRead, false));
    }
    @Override
    public void markRead(long userId, long id) {
        if (messages.selectCount(Wrappers.<Notification>lambdaQuery().eq(Notification::getId, id).eq(Notification::getUserId, userId)) == 0) {
            throw BusinessException.notFound("消息不存在");
        }
        messages.update(null, Wrappers.<Notification>lambdaUpdate().eq(Notification::getId, id).eq(Notification::getUserId, userId)
                .set(Notification::getIsRead, true));
    }
    @Override
    public void markAllRead(long userId) {
        messages.update(null, Wrappers.<Notification>lambdaUpdate().eq(Notification::getUserId, userId).eq(Notification::getIsRead, false)
                .set(Notification::getIsRead, true));
    }
}
