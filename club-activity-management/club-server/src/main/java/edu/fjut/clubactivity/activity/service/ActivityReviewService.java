package edu.fjut.clubactivity.activity.service;
import edu.fjut.clubactivity.activity.vo.ActivityReviewVO;
import edu.fjut.clubactivity.activity.vo.ActivityFeedbackVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;



/** ActivityReview 业务契约；实现位于 impl 包。 */
public interface ActivityReviewService {

    long review(long activityId, long userId, int score, String content);
    PageResult<ActivityReviewVO> listForUser(long userId, PageQuery page);
    ActivityFeedbackVO feedbackForLeader(long activityId, long leaderId, PageQuery page);
    ActivityFeedbackVO feedbackForAdmin(long activityId, PageQuery page);
}
