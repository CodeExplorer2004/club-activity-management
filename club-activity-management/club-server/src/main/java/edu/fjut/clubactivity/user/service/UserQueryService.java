package edu.fjut.clubactivity.user.service;

import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.user.vo.UserSummaryVO;

/** 用户查询业务：管理端用户搜索和社团负责人候选人查询。 */
public interface UserQueryService {
    /** 分页搜索用户，按学号或姓名模糊匹配，并附带角色列表。 */
    PageResult<UserSummaryVO> search(String keyword, PageQuery query);

    /** 分页查询可担任社团负责人的候选人：启用状态且拥有学生角色。 */
    PageResult<UserSummaryVO> leaderCandidates(String keyword, PageQuery query);
}
