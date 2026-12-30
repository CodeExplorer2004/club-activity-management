package edu.fjut.clubactivity.notification.service;

import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.notification.dto.AnnouncementAddDTO;
import edu.fjut.clubactivity.notification.vo.AnnouncementVO;

/** 公告阅读、发布与撤下，独立于个人消息的未读状态。 */
public interface AnnouncementService {
    PageResult<AnnouncementVO> list(long userId, PageQuery page);
    AnnouncementVO detail(long userId, long id);
    PageResult<AnnouncementVO> manage(long userId, PageQuery page);
    void publish(long userId, AnnouncementAddDTO request);
    void withdraw(long userId, long id);
}
