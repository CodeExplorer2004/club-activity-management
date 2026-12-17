package edu.fjut.clubactivity.auth.service;

import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.vo.CurrentUserVO;
import edu.fjut.clubactivity.auth.vo.UserLoginVO;

/** 认证业务：学生注册、学号密码登录、获取当前用户和注销会话。 */
public interface AuthService {

    /** 学号注册并授予学生角色；校验学号唯一与 BCrypt 72 字节密码上限。 */
    long register(UserRegisterDTO request);

    /** 学号密码登录并创建 Sa-Token 会话；不区分账号不存在与密码错误。 */
    UserLoginVO login(UserLoginDTO request);

    /** 返回当前登录用户信息；账号停用或不存在时注销会话。 */
    CurrentUserVO currentUser();

    /** 注销当前登录会话。 */
    void logout();
}
