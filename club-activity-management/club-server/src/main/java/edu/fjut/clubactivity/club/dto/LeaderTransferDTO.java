package edu.fjut.clubactivity.club.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record LeaderTransferDTO(@NotNull @Positive Long leaderUserId) {}
