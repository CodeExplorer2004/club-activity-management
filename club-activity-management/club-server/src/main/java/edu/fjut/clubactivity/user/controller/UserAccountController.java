package edu.fjut.clubactivity.user.controller;
import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.auth.vo.CurrentUserVO;
import edu.fjut.clubactivity.common.Result;
import edu.fjut.clubactivity.user.dto.ProfileUpdateDTO;
import edu.fjut.clubactivity.user.dto.PasswordChangeDTO;
import edu.fjut.clubactivity.user.service.UserAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "本人-账号维护")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/me")
public class UserAccountController {
    private final UserAccountService accounts;
    private final AuthService auth;
    public UserAccountController(UserAccountService accounts, AuthService auth) { this.accounts = accounts; this.auth = auth; }

    @PutMapping("/profile")
    @Operation(summary = "修改本人姓名")
    public Result<CurrentUserVO> updateProfile(@Valid @RequestBody ProfileUpdateDTO request) {
        accounts.updateProfile(StpUtil.getLoginIdAsLong(), request.realName());
        return Result.success(auth.currentUser());
    }

    @PutMapping("/password")
    @Operation(summary = "校验原密码后修改本人密码并使全部会话失效")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeDTO request) {
        accounts.changePassword(StpUtil.getLoginIdAsLong(), request.oldPassword(), request.newPassword());
        return Result.success();
    }
}
