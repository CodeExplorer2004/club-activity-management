package edu.fjut.clubactivity.user.service;
import org.springframework.web.multipart.MultipartFile;
/** 账号维护契约；本人操作的 userId 取自登录态，管理员启停另传操作者 ID。 */
public interface UserAccountService {
    /** 维护本人头像，file为空表示移除。 */
    String updateAvatar(long userId, MultipartFile file);
    /** 管理员封禁或解封账号，提交后注销被封禁用户的会话。 */
    void changeEnabled(long userId, boolean enabled, long operatorId);
    /** 更新当前用户真实姓名。 */
    void updateProfile(long userId, String realName);

    /** 校验原密码后修改密码；CAS 更新防并发覆盖，提交后注销该用户所有会话。 */
    void changePassword(long userId, String oldPassword, String newPassword);
}
