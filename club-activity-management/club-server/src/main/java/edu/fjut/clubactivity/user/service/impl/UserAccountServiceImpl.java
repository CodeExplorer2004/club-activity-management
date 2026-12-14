package edu.fjut.clubactivity.user.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.service.UserAccountService;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
@Service
public class UserAccountServiceImpl implements UserAccountService {
    private final UserMapper users;
    private final PasswordEncoder encoder;
    public UserAccountServiceImpl(UserMapper users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }

    @Override
    @Transactional
    public void changePassword(long userId, String oldPassword, String newPassword) {
        User user = users.selectById(userId);
        if (!encoder.matches(oldPassword, user.getPasswordHash())) throw BusinessException.badRequest("原密码错误");
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) throw BusinessException.badRequest("密码的 UTF-8 编码不能超过72字节");
        if (encoder.matches(newPassword, user.getPasswordHash())) throw BusinessException.badRequest("新密码不能与原密码相同");
        int updated = users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId)
                .eq(User::getPasswordHash, user.getPasswordHash()).set(User::getPasswordHash, encoder.encode(newPassword)));
        if (updated == 0) throw BusinessException.badRequest("密码已变更，请重新登录");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { StpUtil.logout(userId); }
        });
    }

    @Override
    public void updateProfile(long userId, String realName) {
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId).set(User::getRealName, realName.trim()));
    }
}
