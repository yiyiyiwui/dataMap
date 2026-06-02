package com.chinadata.service;

import com.chinadata.dto.LoginDTO;
import com.chinadata.entity.SysUser;

import java.util.Map;

public interface AuthService {

    /** 登录,返回 { token, user } */
    Map<String, Object> login(LoginDTO dto);

    /** 通过 token 查找用户 */
    SysUser parseUser(String token);
}
