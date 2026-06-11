package com.ai.postgraduate.service.impl;

import com.ai.postgraduate.entity.User;
import com.ai.postgraduate.mapper.UserMapper;
import com.ai.postgraduate.service.UserService;
import com.ai.postgraduate.service.WeChatService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private WeChatService weChatService;

    @Override
    public User login(String code, String nickname, String avatar) {
        String openid = weChatService.getOpenid(code);
        
        if (openid == null || openid.isEmpty()) {
            throw new RuntimeException("获取微信openid失败");
        }
        
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getOpenid, openid));
        if (user == null) {
            user = new User();
            user.setOpenid(openid);
            user.setNickname(nickname);
            user.setAvatar(avatar);
            save(user);
        }
        // 已有用户：登录时不覆盖昵称和头像（由个人中心修改入口控制）
        return user;
    }
}
