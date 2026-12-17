package edu.fjut.clubactivity.dashboard.service;

import edu.fjut.clubactivity.dashboard.vo.DashboardVO;

/** 管理端总览统计：用户、社团、活动、报名、签到、评价数量及各社团活动分布。 */
public interface DashboardService {

    /** 管理员总览统计：用户数、启用社团数、已通过活动数、有效报名数、签到数、评价数及社团活动分布。 */
    DashboardVO adminSummary();
}
