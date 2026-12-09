package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.vo.UserSummaryVO;

public interface UserQueryService {
    PageResult<UserSummaryVO> search(String keyword, PageQuery query);
    PageResult<UserSummaryVO> leaderCandidates(String keyword, PageQuery query);
}
