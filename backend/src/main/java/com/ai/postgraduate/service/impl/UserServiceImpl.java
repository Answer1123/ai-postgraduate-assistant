package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.entity.User;
import com.ai.postgraduate.mapper.UserMapper;
import com.ai.postgraduate.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public User login(String code, String nickname, String avatar) {
        String openid = "openid_" + code;
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getOpenid, openid));
        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setNickname(nickname);
            user.setAvatar(avatar);
            save(user);
        } else {
            if (nickname != null) {
                user.setNickname(nickname);
            }
            if (avatar != null) {
                user.setAvatar(avatar);
            }
            updateById(user);
        }
        return user;
    }
}
