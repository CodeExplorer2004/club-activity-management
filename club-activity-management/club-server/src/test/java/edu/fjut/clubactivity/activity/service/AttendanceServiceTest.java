package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.mapper.ActivityAttendanceMapper;
import edu.fjut.clubactivity.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AttendanceServiceTest extends ActivityFlowTestSupport {

    @Autowired private ActivityRegistrationService registrationService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private ActivityAttendanceMapper attendanceMapper;

    @Test
    void onlyOwningLeaderCanCheckInARegisteredStudentDuringActivity() {
        long activityId = openActivity(10);
        long registrationId = registrationService.register(activityId, studentId);
        moveToInProgress(activityId);

        assertThatThrownBy(() -> attendanceService.checkIn(registrationId, outsiderLeaderId))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只能管理自己负责的社团");

        attendanceService.checkIn(registrationId, leaderId);

        assertThat(attendanceMapper.selectCount(null)).isEqualTo(1);
    }
}
