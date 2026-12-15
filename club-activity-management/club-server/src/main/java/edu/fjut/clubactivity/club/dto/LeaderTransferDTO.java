package edu.fjut.clubactivity.club.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
/** 负责人交接请求，目标用户必须是有效的正数用户 ID。 */
public record LeaderTransferDTO(@NotNull @Positive Long leaderUserId) {}
