package edu.fjut.clubactivity.auth.controller;

import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.auth.vo.CurrentUserVO;
import edu.fjut.clubactivity.auth.vo.UserLoginVO;
import edu.fjut.clubactivity.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import edu.fjut.clubactivity.auth.vo.UserRegisterVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证管理", description = "注册、登录与当前用户信息")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "学生注册")
    public Result<UserRegisterVO> register(@Valid @RequestBody UserRegisterDTO request) {
        return Result.success(new UserRegisterVO(authService.register(request)));
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public Result<UserLoginVO> login(@Valid @RequestBody UserLoginDTO request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    @SecurityRequirement(name = "satoken")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户")
    @SecurityRequirement(name = "satoken")
    public Result<CurrentUserVO> me() {
        return Result.success(authService.currentUser());
    }
}
