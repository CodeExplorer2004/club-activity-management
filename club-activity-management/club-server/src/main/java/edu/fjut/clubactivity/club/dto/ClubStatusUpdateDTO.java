package edu.fjut.clubactivity.club.dto;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import jakarta.validation.constraints.NotNull;
/**
 * 管理员修改社团状态，不接收活动或成员的连带处理参数。
 * @param status 目标状态，仅接受 ACTIVE 或 DISABLED
 */
public record ClubStatusUpdateDTO(@NotNull(message = "社团状态不能为空") ClubStatus status) {}
