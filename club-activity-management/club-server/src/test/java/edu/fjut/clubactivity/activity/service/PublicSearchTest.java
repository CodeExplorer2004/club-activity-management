package edu.fjut.clubactivity.activity.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.entity.Club;
import edu.fjut.clubactivity.club.mapper.ClubMapper;
import edu.fjut.clubactivity.common.enums.AuditDecision;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PublicSearchTest extends ActivityFlowTestSupport {
    @Autowired private MockMvc mvc;
    @Autowired private ClubMapper clubs;
    private final LocalDateTime now = LocalDateTime.now().withNano(0);

    @Test
    void clubNameSearchFiltersActiveClubsBeforePaginationAndTrimsBlankKeywords() throws Exception {
        long first = clubService.create(new ClubAddDTO("寻社读书一社", "阅读", leaderId), adminId);
        clubService.create(new ClubAddDTO("寻社读书二社", "阅读", leaderId), adminId);
        long inactive = clubService.create(new ClubAddDTO("寻社读书停用", "阅读", leaderId), adminId);
        clubs.update(null, Wrappers.<Club>lambdaUpdate().eq(Club::getId, inactive).set(Club::getStatus, "INACTIVE"));
        mvc.perform(get("/api/clubs").param("keyword", "  寻社读书  ").param("page", "2").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(first));
        mvc.perform(get("/api/clubs").param("keyword", "寻社读书").param("page", "99"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records").isEmpty());
        mvc.perform(get("/api/clubs").param("keyword", "不存在的名字"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get("/api/clubs").param("keyword", "   "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(4));
        mvc.perform(get("/api/clubs").param("keyword", "' OR 1=1 --"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void activityMatchesTitleOrOrganizerButAlwaysKeepsPublicationAndPhaseBoundaries() throws Exception {
        long first = activity(clubId, "寻活阅读分享", true);
        long second = activity(clubId, "寻活读书会", true);
        long organizer = clubService.create(new ClubAddDTO("寻活主办社", "活动", leaderId), adminId);
        long byOrganizer = activity(organizer, "社团大会", true);
        activity(organizer, "尚未审核", false);
        long cancelled = activity(organizer, "取消活动", true);
        activityService.cancel(cancelled, leaderId, "取消测试");
        long finished = activity(clubId, "寻活往期活动", true);
        moveToFinished(finished);
        activity(clubId, "完全无关", true);
        mvc.perform(get("/api/activities").param("keyword", "  寻活  ").param("phase", "ACTIVE").param("size", "1").param("page", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.records[0].id").value(second));
        mvc.perform(get("/api/activities").param("keyword", "寻活").param("phase", "ALL").param("size", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(4));
        mvc.perform(get("/api/activities").param("keyword", "社团大会").param("phase", "REGISTRATION_OPEN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(byOrganizer));
        mvc.perform(get("/api/activities").param("keyword", "寻活阅读").param("phase", "REGISTRATION_OPEN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records[0].id").value(first));
        mvc.perform(get("/api/activities").param("keyword", "   ").param("phase", "ACTIVE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(4));
        mvc.perform(get("/api/activities").param("keyword", "' OR 1=1 --"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get("/api/activities").param("keyword", "不存在").param("phase", "ACTIVE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.records").isEmpty());
    }

    private long activity(long club, String title, boolean approved) {
        long id = activityService.create(leaderId, new ActivityAddDTO(club, title, "安排", "报告厅", 10,
                now.minusDays(1), now.plusDays(1), now.plusDays(2), now.plusDays(3)));
        if (approved) {
            activityService.submit(id, leaderId);
            activityService.decide(id, adminId, new ActivityAuditDTO(AuditDecision.APPROVE, null));
        }
        return id;
    }
}
