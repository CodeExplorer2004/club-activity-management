package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.vo.UserSummaryVO;
import java.util.List;
import edu.fjut.clubactivity.common.PageQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserQueryServiceTest {

    @Autowired private UserQueryService userQueryService;
    @Autowired private AuthService authService;
    @Autowired private UserMapper userMapper;

    private long zhangId;
    private long liId;

    @BeforeEach
    void setUp() {
        zhangId = authService.register(new UserRegisterDTO("2026123456", "张三", "Password123"));
        liId = authService.register(new UserRegisterDTO("2026987654", "李四", "Password123"));
    }

    @Test
    void searchMatchesStudentNumberOrRealName() {
        List<UserSummaryVO> byNumber = userQueryService.search("12345", new PageQuery(1, 10)).records();
        List<UserSummaryVO> byName = userQueryService.search("李四", new PageQuery(1, 10)).records();

        assertThat(byNumber).extracting(UserSummaryVO::id).containsExactly(zhangId);
        assertThat(byName).extracting(UserSummaryVO::id).containsExactly(liId);
    }

    @Test
    void blankSearchReturnsAllUsersAndIncludesDisabledStateAndRoles() {
        User disabled = userMapper.selectById(liId);
        disabled.setEnabled(false);
        userMapper.updateById(disabled);

        List<UserSummaryVO> users = userQueryService.search(" ", new PageQuery(1, 100)).records();

        assertThat(users).extracting(UserSummaryVO::id).contains(zhangId, liId);
        UserSummaryVO disabledResponse = users.stream()
                .filter(user -> user.id() == liId)
                .findFirst()
                .orElseThrow();
        assertThat(disabledResponse.enabled()).isFalse();
        assertThat(disabledResponse.roles()).containsExactly("STUDENT");
    }
    @Test
    void paginationKeepsTotalOnEmptyPagesAndOrdersTiesById() {
        var sameTime = java.time.LocalDateTime.of(2026, 12, 8, 12, 0);
        User zhang = userMapper.selectById(zhangId);
        User li = userMapper.selectById(liId);
        zhang.setCreatedAt(sameTime);
        li.setCreatedAt(sameTime);
        userMapper.updateById(zhang);
        userMapper.updateById(li);
        var first = userQueryService.search("2026", new PageQuery(1, 1));
        var second = userQueryService.search("2026", new PageQuery(2, 1));
        var empty = userQueryService.search("2026", new PageQuery(20, 1));
        assertThat(first.total()).isEqualTo(2);
        assertThat(first.records()).extracting(UserSummaryVO::id).containsExactly(liId);
        assertThat(second.records()).extracting(UserSummaryVO::id).containsExactly(zhangId);
        assertThat(empty.records()).isEmpty();
        assertThat(empty.total()).isEqualTo(2);
    }

    @Test
    void leaderCandidatesFilterEnabledStudentsBeforePagination() {
        User disabled = userMapper.selectById(liId);
        disabled.setEnabled(false);
        userMapper.updateById(disabled);
        var result = userQueryService.leaderCandidates("", new PageQuery(1, 1));
        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records()).extracting(UserSummaryVO::id).containsExactly(zhangId);
    }

}
