package edu.fjut.clubactivity.club.service;

import edu.fjut.clubactivity.club.dto.JoinApplicationAuditDTO;
import edu.fjut.clubactivity.club.vo.JoinApplicationVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

/** JoinApplication 业务契约；实现位于 impl 包。 */
public interface JoinApplicationService {

    long apply(long clubId, long userId, String reason);

    void decide(long applicationId, long leaderId, JoinApplicationAuditDTO request);

    PageResult<JoinApplicationVO> listForLeader(long leaderId, PageQuery query);

    PageResult<JoinApplicationVO> listForUser(long userId, PageQuery query);
}
