package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.common.BusinessException;
import java.time.LocalDateTime;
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
class ActivityRegistrationServiceTest extends ActivityFlowTestSupport {

    @Autowired private ActivityRegistrationService registrationService;

    @Test
    void registrationRejectsUnapprovedClosedFullAndDuplicateActivity() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        long draftId = activityService.create(leaderId, new edu.fjut.clubactivity.activity.dto.ActivityAddDTO(
                clubId, unique("草稿活动"), "未审核", "教室", 10,
                now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3)));
        assertThatThrownBy(() -> registrationService.register(draftId, studentId))
                .isInstanceOf(BusinessException.class).hasMessage("活动尚未通过审核");

        long notOpenId = approvedActivity(10, now.plusHours(1), now.plusHours(2),
                now.plusHours(3), now.plusHours(4));
        assertThatThrownBy(() -> registrationService.register(notOpenId, studentId))
                .isInstanceOf(BusinessException.class).hasMessage("当前不在报名时间内");

        long fullId = openActivity(1);
        registrationService.register(fullId, studentId);
        assertThatThrownBy(() -> registrationService.register(fullId, otherStudentId))
                .isInstanceOf(BusinessException.class).hasMessage("活动报名人数已满");
        assertThatThrownBy(() -> registrationService.register(fullId, studentId))
                .isInstanceOf(BusinessException.class).hasMessage("不能重复报名同一活动");
    }

    @Test
    void cancellingBeforeDeadlineReleasesCapacity() {
        long activityId = openActivity(1);
        long registrationId = registrationService.register(activityId, studentId);

        registrationService.cancel(registrationId, studentId);
        long otherRegistrationId = registrationService.register(activityId, otherStudentId);

        assertThat(otherRegistrationId).isPositive();
    }
}
