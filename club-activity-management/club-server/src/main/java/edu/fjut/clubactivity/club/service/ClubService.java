package edu.fjut.clubactivity.club.service;

import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.ClubUpdateDTO;
import edu.fjut.clubactivity.club.vo.AdminClubVO;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;

public interface ClubService {
    long create(ClubAddDTO request, long adminId);
    void update(long clubId, ClubUpdateDTO request);
    void transferLeader(long clubId, long nextLeaderId, long adminId);
    PageResult<ClubVO> listPublished(PageQuery query);
    PageResult<AdminClubVO> listForAdmin(PageQuery query);
    PageResult<ClubVO> listForLeader(long leaderId, PageQuery query, String keyword);
    ClubVO detail(long clubId);
    void requireLeader(long clubId, long userId);
}
