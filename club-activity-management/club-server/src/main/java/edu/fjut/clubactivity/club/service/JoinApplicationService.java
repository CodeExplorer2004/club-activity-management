package edu.fjut.clubactivity.club.service;

import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.vo.JoinApplicationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** 入社申请业务：学生提交申请、负责人审批，以及负责人/本人的申请列表查询。 */
public interface JoinApplicationService {

    /** 学生申请加入启用中的社团；同一社团待审申请由唯一约束兜底防重复。 */
    long apply(long clubId, long userId, String reason);

    /** 学生撤回本人待审申请；历史保留，重新申请时新建记录。 */
    void withdraw(long applicationId, long userId);

    /** 社团负责人通过或拒绝入团申请；通过时激活成员关系。 */
    void decide(long applicationId, long leaderId, JoinApplicationAuditDTO request);

    /** 负责人按状态分页查询自己负责社团的入团申请，ALL 表示全部历史。 */
    PageResult<JoinApplicationVO> listForLeader(long leaderId, PageQuery query, String status);

    /** 分页查询用户自己提交的入团申请。 */
    PageResult<JoinApplicationVO> listForUser(long userId, PageQuery query);
}
