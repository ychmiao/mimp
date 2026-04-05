package com.im.service;

import com.im.entity.User;
import java.util.Map;

public interface UserService {

    /**
     * 注册
     */
    void register(String username, String password);

    /**
     * 登录，返回token
     */
    Map<String, Object> login(String username, String password);
}