package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.common.PageQuery;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(ActivityQueryContractTest.TimeFixture.class)
class ActivityQueryContractTest extends ActivityFlowTestSupport {
    @Autowired private Clock clock;

    @Test
    void phaseFilteringPrecedesPaginationAndUsesStableIdOrder() {
        LocalDateTime now = LocalDateTime.now(clock);
        long first = approvedActivity(10, now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3));
        long second = approvedActivity(10, now.minusHours(1), now.plusHours(1), now.plusHours(2), now.plusHours(3));
        approvedActivity(10, now.plusHours(1), now.plusHours(2), now.plusHours(3), now.plusHours(4));
        var page = activityService.listPublished(new PageQuery(2, 1), "REGISTRATION_OPEN", "");
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.records()).extracting("id").containsExactly(second);
        assertThat(activityService.listPublished(new PageQuery(1, 1), "REGISTRATION_OPEN", "").records())
                .extracting("id").containsExactly(first);
        var emptyPage = activityService.listPublished(new PageQuery(3, 1), "REGISTRATION_OPEN", "");
        assertThat(emptyPage.records()).isEmpty();
        assertThat(emptyPage.total()).isEqualTo(2);
    }

    @Test
    void exactEndInstantIsStillInProgressAndIncludedInActiveFilter() {
        LocalDateTime now = LocalDateTime.now(clock);
        long id = approvedActivity(10, now.minusHours(4), now.minusHours(3), now.minusHours(2), now);
        assertThat(activityService.detailPublished(id).phase()).isEqualTo("IN_PROGRESS");
        assertThat(activityService.listPublished(new PageQuery(1, 100), "ACTIVE", "").records())
                .extracting("id").contains(id);
    }

    @Test
    void draftVisibilityAndLeaderOwnershipAreServiceRules() {
        LocalDateTime now = LocalDateTime.now(clock);
        long draft = activityService.create(leaderId, new ActivityAddDTO(clubId, unique("草稿"), "详情", "教室", 10,
                now.plusHours(1), now.plusHours(2), now.plusHours(3), now.plusHours(4)));
        assertThatThrownBy(() -> activityService.detailPublished(draft)).isInstanceOf(BusinessException.class)
                .hasMessage("活动不存在或尚未发布");
        assertThatThrownBy(() -> activityService.detailForLeader(draft, outsiderLeaderId))
                .isInstanceOf(BusinessException.class).hasMessage("只能管理自己负责的社团");
        assertThat(activityService.detailForLeader(draft, leaderId).id()).isEqualTo(draft);
    }

    @TestConfiguration
    static class TimeFixture {
        @Bean @Primary Clock queryTestClock() {
            return Clock.fixed(Instant.parse("2026-12-08T04:00:00Z"), ZoneId.of("Asia/Shanghai"));
        }
    }
}
