package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.entity.ActivityRegistration;
import edu.fjut.clubactivity.activity.vo.ActivityRegistrationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

public interface ActivityRegistrationService {
    long register(long activityId, long userId);
    void cancel(long registrationId, long userId);
    PageResult<ActivityRegistrationVO> listForUser(long userId, PageQuery page);
    PageResult<ActivityRegistrationVO> listForActivity(long activityId, long leaderId, PageQuery page);
    ActivityRegistration requireRegistration(long registrationId);
}
