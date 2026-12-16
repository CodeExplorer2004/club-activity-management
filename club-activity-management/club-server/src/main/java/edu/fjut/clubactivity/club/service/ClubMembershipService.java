package edu.fjut.clubactivity.club.service;
import edu.fjut.clubactivity.club.vo.MyClubVO;
import edu.fjut.clubactivity.club.vo.ClubMemberVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
/** 社团成员关系业务：加入社团列表、负责人查看成员、成员退出和负责人移除成员。 */
public interface ClubMembershipService {
    /** 分页查询用户加入的有效社团；已停用社团不展示。 */
    PageResult<MyClubVO> listForUser(long userId, PageQuery query);
    /** 社团负责人查看本社团有效成员；校验负责人身份。 */
    PageResult<ClubMemberVO> listForLeader(long clubId, long leaderId, PageQuery query);
    /** 成员退出社团；负责人需先由管理员交接后才能退出。 */
    void leave(long clubId, long userId);
    /** 负责人移除本社团成员；不能移除负责人本人。 */
    void remove(long clubId, long leaderId, long userId);
}
