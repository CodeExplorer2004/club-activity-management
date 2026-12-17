package edu.fjut.clubactivity.club.dto;
import edu.fjut.clubactivity.club.enums.ClubStatus;
import jakarta.validation.constraints.NotNull;
/** 管理员修改社团状态。 */
public record ClubStatusUpdateDTO(@NotNull(message = "社团状态不能为空") ClubStatus status) {}
