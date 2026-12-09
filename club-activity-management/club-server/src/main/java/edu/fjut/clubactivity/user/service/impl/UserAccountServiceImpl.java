package edu.fjut.clubactivity.user.service.impl;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.fjut.clubactivity.user.entity.User;
import edu.fjut.clubactivity.user.mapper.UserMapper;
import edu.fjut.clubactivity.user.service.UserAccountService;
import org.springframework.stereotype.Service;
@Service
public class UserAccountServiceImpl implements UserAccountService {
    private final UserMapper users;
    public UserAccountServiceImpl(UserMapper users) { this.users = users; }

    @Override
    public void updateProfile(long userId, String realName) {
        users.update(null, Wrappers.<User>lambdaUpdate().eq(User::getId, userId).set(User::getRealName, realName.trim()));
    }
}
