package edu.fjut.clubactivity.user.service;
public interface UserAccountService {
    void updateProfile(long userId, String realName);
    void changePassword(long userId, String oldPassword, String newPassword);
}
