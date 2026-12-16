package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.activity.vo.ActivityReviewVO;
import edu.fjut.clubactivity.activity.vo.ActivityFeedbackVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;



/** 活动评价与反馈查询：本人评价列表、负责人/管理员查看活动反馈、提交评价。 */
public interface ActivityReviewService {

    /** 提交活动评价（1-5 分）；仅活动已结束、本人已签到且未评价过时可提交。 */
    long review(long activityId, long userId, int score, String content);

    /** 分页查询用户自己提交过的活动评价。 */
    PageResult<ActivityReviewVO> listForUser(long userId, PageQuery page);

    /** 社团负责人查看本社团活动的评价与平均分；校验社团归属。 */
    ActivityFeedbackVO feedbackForLeader(long activityId, long leaderId, PageQuery page);

    /** 管理员查看任意活动的评价与平均分。 */
    ActivityFeedbackVO feedbackForAdmin(long activityId, PageQuery page);
}
