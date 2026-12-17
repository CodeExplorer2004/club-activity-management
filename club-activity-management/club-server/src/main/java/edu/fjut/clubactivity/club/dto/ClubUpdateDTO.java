package edu.fjut.clubactivity.club.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** 修改社团名称与简介请求，两项均必填。 */
public record ClubUpdateDTO(
        @NotBlank(message = "社团名称不能为空") @Size(max = 100) String name,
        @NotBlank(message = "社团简介不能为空") @Size(max = 1000) String description) {}
