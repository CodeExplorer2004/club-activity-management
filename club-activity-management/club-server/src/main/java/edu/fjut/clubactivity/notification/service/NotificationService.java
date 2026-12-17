package edu.fjut.clubactivity.notification.service;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.notification.vo.NotificationVO;
import java.util.List;
public interface NotificationService {
    /** 只在业务事务中调用，多个接收人批量写入。 */
    void send(List<Long> users, String type, String title, String content);
    PageResult<NotificationVO> list(long userId, PageQuery page, String readStatus);
    long unreadCount(long userId);
    void markRead(long userId, long id);
    void markAllRead(long userId);
}
