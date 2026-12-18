package edu.fjut.clubactivity.auth.service.impl;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.service.AuthService;
import edu.fjut.clubactivity.auth.vo.CurrentUserVO;
import edu.fjut.clubactivity.auth.vo.UserLoginVO;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.enums.RoleCode;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.mapper.UserRoleMapper;
import edu.fjut.clubactivity.user.service.UserRoleService;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;

    private final UserRoleService userRoleService;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserMapper userMapper,
                       UserRoleService userRoleService,
                       UserRoleMapper userRoleMapper,
                       PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.userRoleService = userRoleService;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /** 学号注册：校验学号唯一与 BCrypt 72 字节上限，写入后默认授予学生角色。 */
    @Transactional
    @Override
    public long register(UserRegisterDTO request) {
        String studentNo = request.studentNo().trim();
        if (findByStudentNo(studentNo) != null) {
            throw BusinessException.badRequest("该学号已经注册");
        }
        // BCrypt 只处理前 72 字节；提前给出业务错误，避免底层 IllegalArgumentException 变成 500。
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
            throw BusinessException.badRequest("密码的 UTF-8 编码不能超过72字节");
        }

        User user = new User();
        user.setStudentNo(studentNo);
        user.setRealName(request.realName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEnabled(true);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException conflict) {
            throw BusinessException.badRequest("该学号已经注册");
        }

        userRoleService.grantIfAbsent(user.getId(), RoleCode.STUDENT);
        return user.getId();
    }

    /** 学号密码登录，成功创建 Sa-Token 会话并返回 token 与当前用户信息。 */
    @Override
    @Transactional
    public UserLoginVO login(UserLoginDTO request) {
        // 校验密码到创建会话期间持有用户行锁，与改密串行，防止旧密码在注销后补建会话。
        User user = userMapper.selectByStudentNoForUpdate(request.studentNo().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            // 不区分账号不存在和密码错误，避免向外泄露有效账号信息。
            throw BusinessException.badRequest("学号或密码错误");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw BusinessException.forbidden("账号已被停用");
        }

        StpUtil.login(user.getId());
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        return new UserLoginVO(tokenInfo.getTokenName(), tokenInfo.getTokenValue(), toResponse(user));
    }

    /** 返回当前登录用户；若账号已停用或不存在则注销会话并返回 401。 */
    @Override
    public CurrentUserVO currentUser() {
        StpUtil.checkLogin();
        long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            StpUtil.logout();
            throw BusinessException.unauthorized("账号不存在或已被停用");
        }
        return toResponse(user);
    }

    /** 注销当前请求的登录会话。 */
    @Override
    public void logout() {
        StpUtil.checkLogin();
        StpUtil.logout();
    }

    private User findByStudentNo(String studentNo) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, studentNo));
    }

    private CurrentUserVO toResponse(User user) {
        List<String> roles = userRoleMapper.selectRoleCodes(user.getId());
        return new CurrentUserVO(
                user.getId(), user.getStudentNo(), user.getRealName(), List.copyOf(roles), user.getAvatarUrl());
    }
}
