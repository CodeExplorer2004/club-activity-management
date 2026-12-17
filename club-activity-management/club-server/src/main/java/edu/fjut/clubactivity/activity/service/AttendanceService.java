package edu.fjut.clubactivity.activity.service;



/** 活动签到业务：仅活动所属社团负责人可在活动进行期间为有效报名签到。 */
public interface AttendanceService {

    /** 为有效报名记录签到；仅活动所属社团负责人可在活动进行期间操作。 */
    void checkIn(long registrationId, long leaderId);
}
