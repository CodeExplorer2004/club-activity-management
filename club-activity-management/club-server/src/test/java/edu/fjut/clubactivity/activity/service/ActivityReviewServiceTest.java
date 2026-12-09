package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ActivityReviewServiceTest extends ActivityFlowTestSupport {

    @Autowired private ActivityRegistrationService registrationService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private ActivityReviewService reviewService;

    @Test
    void onlyCheckedInStudentCanReviewFinishedActivityOnce() {
        long activityId = openActivity(10);
        long registrationId = registrationService.register(activityId, studentId);

        moveToFinished(activityId);
        assertThatThrownBy(() -> reviewService.review(activityId, studentId, 5, "尚未签到"))
                .isInstanceOf(BusinessException.class).hasMessage("只有已签到学生可以评价");

        moveToInProgress(activityId);
        attendanceService.checkIn(registrationId, leaderId);
        moveToFinished(activityId);
        reviewService.review(activityId, studentId, 5, "活动内容很好");

        assertThatThrownBy(() -> reviewService.review(activityId, studentId, 4, "重复评价"))
                .isInstanceOf(BusinessException.class).hasMessage("不能重复评价同一活动");
    }

    @Test
    void reviewScoreMustBeBetweenOneAndFive() {
        long activityId = openActivity(10);
        long registrationId = registrationService.register(activityId, studentId);
        moveToInProgress(activityId);
        attendanceService.checkIn(registrationId, leaderId);
        moveToFinished(activityId);

        assertThatThrownBy(() -> reviewService.review(activityId, studentId, 6, "超出范围"))
                .isInstanceOf(BusinessException.class).hasMessage("评分必须在1到5之间");
    }
}
