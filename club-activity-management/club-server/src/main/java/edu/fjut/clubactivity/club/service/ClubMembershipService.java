package edu.fjut.clubactivity.club.service;
import edu.fjut.clubactivity.club.vo.MyClubVO;
import edu.fjut.clubactivity.club.vo.ClubMemberVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
public interface ClubMembershipService {
    PageResult<MyClubVO> listForUser(long userId, PageQuery query);
    PageResult<ClubMemberVO> listForLeader(long clubId, long leaderId, PageQuery query);
    void leave(long clubId, long userId);
    void remove(long clubId, long leaderId, long userId);
}
