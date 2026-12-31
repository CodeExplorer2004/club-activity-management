package edu.fjut.clubactivity.activity.service;

import edu.fjut.clubactivity.activity.dto.ActivityAddDTO;
import edu.fjut.clubactivity.activity.dto.ActivityAuditDTO;
import edu.fjut.clubactivity.activity.entity.Activity;
import edu.fjut.clubactivity.activity.vo.ActivityVO;
import edu.fjut.clubactivity.activity.vo.AdminActivityRecordVO;
import edu.fjut.clubactivity.activity.vo.ActivityAuditVO;
import edu.fjut.clubactivity.activity.vo.MyActivityVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** 活动管理与发布可见性规则。 */
public interface ActivityService {
    /** 负责人创建草稿活动；校验社团归属与时间合法性。 */
    long create(long leaderId, ActivityAddDTO request);

    /** 负责人修改未被审核通过的活动（草稿、驳回或撤回状态）。 */
    void update(long activityId, long leaderId, ActivityAddDTO request);

    /** 负责人将草稿/驳回/撤回的活动提交审核。 */
    void submit(long activityId, long leaderId);

    /** 负责人撤回待审核的活动，恢复为可编辑状态。 */
    void withdraw(long activityId, long leaderId);

    /** 负责人取消未开始的活动并记录原因。 */
    void cancel(long activityId, long leaderId, String reason);

    /** 管理员审核活动：通过或驳回，驳回时需填写原因。 */
    void decide(long activityId, long adminId, ActivityAuditDTO request);

    /** 分页查询已发布活动，按实时阶段及标题或主办社团关键词过滤；过滤发生在分页前。 */
    PageResult<ActivityVO> listPublished(PageQuery page, String phase, String keyword);

    /** 负责人分页查询本社团活动，可按实时阶段过滤。 */
    PageResult<ActivityVO> listForLeader(long leaderId, PageQuery page, String phase);

    /** 管理员分页查询待审核活动。 */
    PageResult<ActivityVO> listPending(PageQuery page);

    /** 查询当前已通过、已驳回、已取消活动；真实处理时间倒序，缺失时间置后。 */
    PageResult<AdminActivityRecordVO> listProcessed(PageQuery page, String status, String keyword);

    /** 管理员只读详情，覆盖停用社团及全部当前状态，不改变公共查询规则。 */
    ActivityVO detailForAdmin(long activityId);

    /** 分页查询已有审核记录；活动不存在返回404，无记录返回空页。 */
    PageResult<ActivityAuditVO> listAudits(long activityId, PageQuery page);

    /** 查看已发布活动详情；未通过审核的活动不可见。 */
    ActivityVO detailPublished(long activityId);

    /** 学生查看本人报名活动的详情，保留已取消、已结束活动的历史可见性。 */
    MyActivityVO detailForUser(long activityId, long userId);

    /** 负责人查看本社团活动详情（含未发布状态）。 */
    ActivityVO detailForLeader(long activityId, long leaderId);

    /** 按主键取活动，不存在时抛出业务异常。 */
    Activity requireActivity(long activityId);

    /** 在写事务中按社团、活动顺序加锁并校验现任负责人。 */
    Activity lockForLeader(long activityId, long leaderId);
}
