package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.vo.ActivityVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** 活动管理与发布可见性规则。 */
public interface ActivityService {
    long create(long leaderId, ActivityAddDTO request);
    void update(long activityId, long leaderId, ActivityAddDTO request);
    void submit(long activityId, long leaderId);
    void withdraw(long activityId, long leaderId);
    void cancel(long activityId, long leaderId, String reason);
    void decide(long activityId, long adminId, ActivityAuditDTO request);
    PageResult<ActivityVO> listPublished(PageQuery page, String phase);
    PageResult<ActivityVO> listForLeader(long leaderId, PageQuery page, String phase);
    PageResult<ActivityVO> listPending(PageQuery page);
    ActivityVO detailPublished(long activityId);
    ActivityVO detailForLeader(long activityId, long leaderId);
    Activity requireActivity(long activityId);
}
