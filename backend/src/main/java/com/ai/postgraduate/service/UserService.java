package com.ai.postgraduate.service;

import com.ai.postgraduate.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;

public interface UserService extends IService<User> {
    User login(String code, String nickname, String avatar);
}
