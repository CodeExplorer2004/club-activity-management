package edu.fjut.clubactivity.club.vo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
/**
 * 本人已加入的启用社团，待审申请不作为成员关系返回。
 * @param clubId 已加入社团的 ID
 * @param name 社团名称
 * @param description 社团简介
 * @param memberRole 社团内身份 MEMBER 或 LEADER，不等同于系统访问角色
 * @param joinedAt 最近一次加入或重新激活成员关系的时间
 * @param logoUrl 社团 Logo 的同源相对 URL，未设置时为空
 */
@Schema(description = "本人已加入的启用社团")
public record MyClubVO(long clubId, String name, String description, String memberRole, LocalDateTime joinedAt, String logoUrl) {}
