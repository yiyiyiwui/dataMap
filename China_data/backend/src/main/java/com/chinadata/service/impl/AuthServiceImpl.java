package com.chinadata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chinadata.common.BizException;
import com.chinadata.dto.LoginDTO;
import com.chinadata.entity.SysUser;
import com.chinadata.mapper.SysUserMapper;
import com.chinadata.security.JwtUtil;
import com.chinadata.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;

    @Override
    public Map<String, Object> login(LoginDTO dto) {
        SysUser u = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername()));
        if (u == null) throw new BizException(401, "用户名或密码错误");
        if (!BCrypt.checkpw(dto.getPassword(), u.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        String token = jwtUtil.sign(u.getId(), u.getUsername(), u.getRole());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("token", token);
        r.put("user", maskUser(u));
        return r;
    }

    @Override
    public SysUser parseUser(String token) {
        Long uid = jwtUtil.parseUserId(token);
        if (uid == null) return null;
        return userMapper.selectById(uid);
    }

    private Map<String, Object> maskUser(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("displayName", u.getDisplayName());
        m.put("role", u.getRole());
        return m;
    }
}
