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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 当前登录用户的账号维护接口，用户身份取自登录态。 */
@Tag(name = "本人-账号维护")
@SecurityRequirement(name = "satoken")
@RestController
@RequestMapping("/api/me")
public class UserAccountController {
    private final UserAccountService accounts;
    private final AuthService auth;
    public UserAccountController(UserAccountService accounts, AuthService auth) { this.accounts = accounts; this.auth = auth; }

    /** 上传或更换本人头像，multipart 字段为 file，成功返回新的 avatarUrl。 */
    @PostMapping("/avatar")
    @Operation(summary = "上传或更换本人头像")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.success(Map.of("avatarUrl", accounts.updateAvatar(StpUtil.getLoginIdAsLong(), file)));
    }
    /** 移除本人头像；没有头像时也成功返回，前端恢复默认展示。 */
    @DeleteMapping("/avatar")
    @Operation(summary = "移除本人头像")
    public Result<Void> removeAvatar() {
        accounts.updateAvatar(StpUtil.getLoginIdAsLong(), null);
        return Result.success();
    }

    /** 修改本人姓名并返回更新后的当前用户信息。 */
    @PutMapping("/profile")
    @Operation(summary = "修改本人姓名")
    public Result<CurrentUserVO> updateProfile(@Valid @RequestBody ProfileUpdateDTO request) {
        accounts.updateProfile(StpUtil.getLoginIdAsLong(), request.realName());
        return Result.success(auth.currentUser());
    }

    /** 校验原密码后修改本人密码，成功后该用户全部会话失效需重新登录。 */
    @PutMapping("/password")
    @Operation(summary = "校验原密码后修改本人密码并使全部会话失效")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeDTO request) {
        accounts.changePassword(StpUtil.getLoginIdAsLong(), request.oldPassword(), request.newPassword());
        return Result.success();
    }
}
