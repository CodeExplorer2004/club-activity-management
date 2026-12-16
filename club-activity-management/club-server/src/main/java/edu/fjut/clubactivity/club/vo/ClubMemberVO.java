package edu.fjut.clubactivity.club.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
/** 负责人可见的社团成员信息；memberRole 为社团内角色（MEMBER/LEADER），joinedAt 为加入时间。 */
@Schema(description = "负责人可见的社团成员信息")
public record ClubMemberVO(long userId, String studentNo, String realName, String memberRole, LocalDateTime joinedAt) {}
