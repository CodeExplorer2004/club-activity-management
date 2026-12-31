package edu.fjut.clubactivity.user.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import cn.dev33.satoken.stp.StpUtil;
import edu.fjut.clubactivity.common.BusinessException;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.service.UserAccountService;
import org.springframework.stereotype.Service;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
/** 账号维护实现，负责资料更新、凭据变更、封禁及头像引用与文件清理的一致性。 */
@Service
public class UserAccountServiceImpl implements UserAccountService {
    private final UserMapper users;
    private final PasswordEncoder encoder;
    private final ImageStorageService images;
    public UserAccountServiceImpl(UserMapper users, PasswordEncoder encoder, ImageStorageService images) { this.users = users; this.encoder = encoder; this.images = images; }

    /**
     * 修改本人密码。
     * 校验原密码与 BCrypt 72 字节上限；更新时以旧密码哈希作为条件做 CAS 防并发覆盖，
     * 并在事务提交后注销该用户所有会话，避免旧会话在改密后继续有效。
     */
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
            /** 事务提交成功后再注销全部会话，回滚时不误踢用户。 */
            @Override
            public void afterCommit() { StpUtil.logout(userId); }
        });
    }

    /** 账号状态与登录共用用户行锁，提交成功后才注销会话。 */
    @Override
    @Transactional
    public void changeEnabled(long userId, boolean enabled, long operatorId) {
        if (!enabled && userId == operatorId) throw BusinessException.badRequest("不能封禁当前登录账号");
        User user = users.selectForUpdate(userId);
        if (user == null) throw BusinessException.notFound("用户不存在");
        if (Boolean.valueOf(enabled).equals(user.getEnabled())) return;
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId).set(User::getEnabled, enabled));
        if (!enabled) TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { StpUtil.logout(userId); }
        });
    }

    /** 锁定用户行串行更换头像；file 为空表示移除，旧文件待事务提交后清理。 */
    @Override
    @Transactional
    public String updateAvatar(long userId, MultipartFile file) {
        User user = users.selectForUpdate(userId);
        String url = file == null ? null : images.save(file, user.getAvatarUrl());
        if (file == null) images.removeAfterCommit(user.getAvatarUrl());
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId).set(User::getAvatarUrl, url));
        return url;
    }

    /** 更新当前用户的真实姓名。 */
    @Override
    public void updateProfile(long userId, String realName) {
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId).set(User::getRealName, realName.trim()));
    }
}
