package edu.fjut.clubactivity.dashboard.service;

import edu.fjut.clubactivity.dashboard.vo.DashboardVO;

/** Dashboard 业务契约；实现位于 impl 包。 */
public interface DashboardService {

    /** 管理员总览统计：用户数、启用社团数、已通过活动数、有效报名数、签到数、评价数及社团活动分布。 */
    DashboardVO adminSummary();
}
