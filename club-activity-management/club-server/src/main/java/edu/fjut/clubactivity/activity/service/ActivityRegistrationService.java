package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.vo.ActivityRegistrationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** 活动报名业务：学生报名/取消、本人报名列表、负责人查看名单及按主键获取报名记录。 */
public interface ActivityRegistrationService {
    /** 学生报名已发布且未开始的活动；校验社团成员身份与容量，取消后可复用原记录重新报名。 */
    long register(long activityId, long userId);

    /** 取消本人尚未签到的有效报名；活动已开始后不可取消。 */
    void cancel(long registrationId, long userId);

    /** 分页查询用户自己的报名记录。 */
    PageResult<ActivityRegistrationVO> listForUser(long userId, PageQuery page);

    /** 社团负责人按学号或姓名关键词查询指定活动的报名名单；校验社团归属，过滤先于分页。 */
    PageResult<ActivityRegistrationVO> listForActivity(long activityId, long leaderId, PageQuery page, String keyword);

    /** 按主键取报名记录，不存在时抛出业务异常。 */
    ActivityRegistration requireRegistration(long registrationId);
}
