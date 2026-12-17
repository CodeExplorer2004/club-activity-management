package edu.fjut.clubactivity.club.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
/** 本人已加入的启用社团；memberRole 为社团内角色，用于区分成员与负责人视图。 */
@Schema(description = "本人已加入的启用社团")
public record MyClubVO(long clubId, String name, String description, String memberRole, LocalDateTime joinedAt, String logoUrl) {}
