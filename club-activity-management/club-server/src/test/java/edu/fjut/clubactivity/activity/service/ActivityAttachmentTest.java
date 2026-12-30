package edu.fjut.clubactivity.activity.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:attachments;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ActivityAttachmentTest extends ActivityFlowTestSupport {
    @TempDir static Path directory;
    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry properties) {
        properties.add("club.upload.attachment-dir", () -> directory.toString());
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes();
    private static final MockMultipartFile PLAN = new MockMultipartFile("file", "策划书.pdf", "application/pdf", PDF);

    private String token(long userId) throws Exception {
        var request = java.util.Map.of("studentNo", userMapper.selectById(userId).getStudentNo(),
                "password", userId == adminId ? "admin123" : "Password123");
        var result = mvc.perform(post("/api/auth/login").contentType("application/json").content(json.writeValueAsBytes(request)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).at("/data/tokenValue").asText();
    }

    private long draft() {
        LocalDateTime now = LocalDateTime.now();
        return activityService.create(leaderId, new ActivityAddDTO(clubId, "新活动", "说明", "礼堂", 10,
                now.plusDays(1), now.plusDays(2), now.plusDays(3), now.plusDays(4)));
    }

    private String path(long id) {
        return "/api/activities/" + id + "/attachments";
    }

    private ResultActions upload(String path, String who, String category, MockMultipartFile file) throws Exception {
        return mvc.perform(multipart(path).file(file).param("category", category).header("satoken", who));
    }

    private long firstId(String path, String who) throws Exception {
        var result = mvc.perform(get(path).header("satoken", who)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].storageKey").doesNotExist()).andReturn();
        return json.readTree(result.getResponse().getContentAsByteArray()).at("/data/records/0/id").longValue();
    }

    @Test
    void planFollowsActivityAndIsFrozenDuringReview() throws Exception {
        long activityId = draft();
        String path = path(activityId);
        String leader = token(leaderId), admin = token(adminId);
        upload(path, leader, "PLAN", PLAN).andExpect(status().isOk());
        long id = firstId(path, leader);
        String file = path + "/" + id;
        mvc.perform(get(path).header("satoken", leader)).andExpect(jsonPath("$.data.records[0].originalName").value("策划书.pdf"))
                .andExpect(jsonPath("$.data.records[0].uploaderName").value("负责人甲"))
                .andExpect(jsonPath("$.data.records[0].sizeBytes").value(PDF.length));
        String other = path(draft());
        mvc.perform(get(other + "/" + id + "/download").header("satoken", leader)).andExpect(status().isNotFound());
        mvc.perform(delete(other + "/" + id).header("satoken", leader)).andExpect(status().isNotFound());
        activityService.submit(activityId, leaderId);
        mvc.perform(get(file + "/download").header("satoken", admin)).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andExpect(content().bytes(PDF));
        upload(path, leader, "PLAN", PLAN).andExpect(status().isBadRequest());
        mvc.perform(delete(file).header("satoken", leader)).andExpect(status().isBadRequest());
        activityService.withdraw(activityId, leaderId);
        mvc.perform(delete(file).header("satoken", leader)).andExpect(status().isOk());
        mvc.perform(get(path).header("satoken", leader)).andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void onlyCurrentLeaderCanWriteAndAdminCanReadAfterDisable() throws Exception {
        long id = openActivity(5);
        String path = path(id);
        String leader = token(leaderId), admin = token(adminId), other = token(outsiderLeaderId);
        upload(path, leader, "SUMMARY", PLAN).andExpect(status().isBadRequest());
        moveToFinished(id);
        upload(path, leader, "PLAN", PLAN).andExpect(status().isBadRequest());
        upload(path, leader, "SUMMARY", PLAN).andExpect(status().isOk());
        String file = path + "/" + firstId(path, leader);
        byte[] photo = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aN1cAAAAASUVORK5CYII=");
        upload(path, leader, "PHOTO", new MockMultipartFile("file", "照片.png", "image/png", photo)).andExpect(status().isOk());
        mvc.perform(get(path).param("size", "1").header("satoken", admin)).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records.length()").value(1)).andExpect(jsonPath("$.data.records[0].category").value("PHOTO"));
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(file + "/download")).andExpect(status().isUnauthorized());
        for (String denied : new String[]{other, token(studentId)}) {
            mvc.perform(get(path).header("satoken", denied)).andExpect(status().isForbidden());
            mvc.perform(get(file + "/download").header("satoken", denied)).andExpect(status().isForbidden());
            upload(path, denied, "SUMMARY", PLAN).andExpect(status().isForbidden());
        }
        mvc.perform(delete(file).header("satoken", admin)).andExpect(status().isForbidden());
        clubService.transferLeader(clubId, outsiderLeaderId, adminId);
        mvc.perform(get(file + "/download").header("satoken", leader)).andExpect(status().isForbidden());
        mvc.perform(get(file + "/download").header("satoken", other)).andExpect(content().bytes(PDF));
        clubService.changeStatus(clubId, ClubStatus.DISABLED);
        mvc.perform(delete(file).header("satoken", other)).andExpect(status().isNotFound());
        mvc.perform(get(file + "/download").header("satoken", admin)).andExpect(content().bytes(PDF));
    }

    @Test
    void rejectsFalseSignaturesUnsafeNamesWrongTypesAndOversizeFiles() throws Exception {
        String path = path(draft()), leader = token(leaderId);
        upload(path, leader, "OTHER", PLAN).andExpect(status().isBadRequest());
        upload(path, leader, "PHOTO", PLAN).andExpect(status().isBadRequest());
        for (MockMultipartFile file : new MockMultipartFile[]{
                new MockMultipartFile("file", "../计划.pdf", "application/pdf", PDF),
                new MockMultipartFile("file", "bad.pdf", "application/pdf", "bad".getBytes()),
                new MockMultipartFile("file", "plan.pdf", "text/plain", PDF),
                new MockMultipartFile("file", "plan.txt", "application/pdf", PDF),
                new MockMultipartFile("file", "plan.pdf", "application/pdf", java.util.Arrays.copyOf(PDF, 10 * 1024 * 1024 + 1))}) {
            upload(path, leader, "PLAN", file).andExpect(status().isBadRequest());
        }
        mvc.perform(get(path).header("satoken", leader)).andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void rollbackDiscardsNewUploadsAndOnlyCommittedDeleteRemovesOriginal() throws Exception {
        String leader = token(leaderId), path = path(draft());
        upload(path, leader, "PLAN", PLAN).andExpect(status().isOk());
        String file = path + "/" + firstId(path, leader);
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TestTransaction.start();
        mvc.perform(delete(file).header("satoken", leader)).andExpect(status().isOk());
        upload(path, leader, "PLAN", new MockMultipartFile("file", "暂存.pdf", "application/pdf", PDF)).andExpect(status().isOk());
        TestTransaction.flagForRollback();
        TestTransaction.end();
        mvc.perform(get(file + "/download").header("satoken", leader)).andExpect(content().bytes(PDF));
        mvc.perform(delete(file).header("satoken", leader)).andExpect(status().isOk());
        assertThat(directory).isEmptyDirectory();
    }
}
