package edu.fjut.clubactivity.club.service;

import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.vo.JoinApplicationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** JoinApplication 业务契约；实现位于 impl 包。 */
public interface JoinApplicationService {

    /** 学生申请加入启用中的社团；同一社团待审申请由唯一约束兜底防重复。 */
    long apply(long clubId, long userId, String reason);

    /** 社团负责人通过或拒绝入团申请；通过时激活成员关系。 */
    void decide(long applicationId, long leaderId, JoinApplicationAuditDTO request);

    /** 负责人分页查询自己负责社团的入团申请。 */
    PageResult<JoinApplicationVO> listForLeader(long leaderId, PageQuery query);

    /** 分页查询用户自己提交的入团申请。 */
    PageResult<JoinApplicationVO> listForUser(long userId, PageQuery query);
}
