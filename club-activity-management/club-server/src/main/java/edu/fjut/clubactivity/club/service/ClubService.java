package edu.fjut.clubactivity.club.service;

import edu.fjut.clubactivity.club.dto.ClubAddDTO;
import edu.fjut.clubactivity.club.dto.ClubUpdateDTO;
import edu.fjut.clubactivity.club.vo.AdminClubVO;
import edu.fjut.clubactivity.club.vo.ClubVO;
import edu.fjut.clubactivity.common.PageQuery;
import edu.fjut.clubactivity.common.PageResult;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import org.springframework.web.multipart.MultipartFile;


/** 社团管理业务：创建、交接负责人、修改资料及公开/管理员/负责人查询；同时提供负责人身份校验。 */
public interface ClubService {
    /** 负责人维护本人社团图片；file为空表示移除。 */
    String updateLogo(long clubId, long userId, MultipartFile file);
    /** 管理员修改社团状态，不连带清理业务记录。 */
    void changeStatus(long clubId, ClubStatus status);
    /** 写操作先锁社团，再校验现任负责人，和停用串行。 */
    void requireLeaderForUpdate(long clubId, long userId);
    /** 管理员创建社团，指定的启用学生成为负责人并建立相应成员关系。 */
    long create(ClubAddDTO request, long adminId);
    /** 管理员修改社团信息。 */
    void update(long clubId, ClubUpdateDTO request);
    /** 管理员交接社团负责人；同步角色与待审申请，并按主键顺序锁双方用户行避免死锁。 */
    void transferLeader(long clubId, long nextLeaderId, long adminId);
    /** 分页查询已启用社团（公开列表），按社团名称关键词过滤。 */
    PageResult<ClubVO> listPublished(PageQuery query, String keyword);
    /** 管理员分页查询全部社团。 */
    PageResult<AdminClubVO> listForAdmin(PageQuery query);
    /** 负责人分页查询自己负责的社团，可按关键词过滤。 */
    PageResult<ClubVO> listForLeader(long leaderId, PageQuery query, String keyword);
    /** 查看社团详情。 */
    ClubVO detail(long clubId);
    /** 校验用户是否为该社团负责人，否则抛出权限业务异常。 */
    void requireLeader(long clubId, long userId);
}
