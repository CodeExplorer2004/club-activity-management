package edu.fjut.clubactivity.dashboard.service;

import edu.fjut.clubactivity.dashboard.vo.DashboardVO;

/** Dashboard 业务契约；实现位于 impl 包。 */
public interface DashboardService {

    DashboardVO adminSummary();
}
