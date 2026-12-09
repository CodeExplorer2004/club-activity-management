package edu.fjut.clubactivity.activity.service;



/** Attendance 业务契约；实现位于 impl 包。 */
public interface AttendanceService {

    void checkIn(long registrationId, long leaderId);
}
