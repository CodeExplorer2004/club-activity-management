package edu.fjut.clubactivity.activity.service;



/** Attendance 业务契约；实现位于 impl 包。 */
public interface AttendanceService {

    /** 为有效报名记录签到；仅活动所属社团负责人可在活动进行期间操作。 */
    void checkIn(long registrationId, long leaderId);
}
