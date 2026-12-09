package edu.fjut.clubactivity.auth.service;

import edu.fjut.clubactivity.auth.dto.UserLoginDTO;
import edu.fjut.clubactivity.auth.dto.UserRegisterDTO;
import edu.fjut.clubactivity.auth.vo.CurrentUserVO;
import edu.fjut.clubactivity.auth.vo.UserLoginVO;

/** Auth 业务契约；实现位于 impl 包。 */
public interface AuthService {

    long register(UserRegisterDTO request);

    UserLoginVO login(UserLoginDTO request);

    CurrentUserVO currentUser();

    void logout();
}
