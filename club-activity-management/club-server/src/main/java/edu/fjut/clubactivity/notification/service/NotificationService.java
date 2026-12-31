package edu.fjut.clubactivity.notification.service;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.notification.vo.NotificationVO;
import java.util.List;
/** 业务结果通知契约：业务事务负责发送，登录用户只能查询和标记本人的消息。 */
public interface NotificationService {
    /** 只在业务事务中调用，多个接收人批量写入。 */
    void send(List<Long> users, String type, String title, String content);
    /** 按接收人分页查询；readStatus 为空表示全部，查询结果不包含接收人 ID。 */
    PageResult<NotificationVO> list(long userId, PageQuery page, String readStatus);
    /** 统计指定接收人的全部未读消息。 */
    long unreadCount(long userId);
    /** 将指定接收人的单条消息标记已读，消息不属于本人时返回不存在。 */
    void markRead(long userId, long id);
    /** 将指定接收人的全部未读消息标记已读，与当前列表筛选无关。 */
    void markAllRead(long userId);
}
