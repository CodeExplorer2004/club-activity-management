package edu.fjut.clubactivity.club.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
@Schema(description = "本人已加入的启用社团")
public record MyClubVO(long clubId, String name, String description, String memberRole, LocalDateTime joinedAt) {}
