package edu.fjut.clubactivity.activity.service;



/** ActivityReview 业务契约；实现位于 impl 包。 */
public interface ActivityReviewService {

    long review(long activityId, long userId, int score, String content);
}
