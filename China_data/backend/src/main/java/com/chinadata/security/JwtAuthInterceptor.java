package com.chinadata.security;

import com.chinadata.common.BizException;
import com.chinadata.entity.SysUser;
import com.chinadata.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest req,
                             @NonNull HttpServletResponse res,
                             @NonNull Object handler) {
        String token = extractToken(req);
        if (token == null) throw new BizException(401, "未登录");
        SysUser u = authService.parseUser(token);
        if (u == null) throw new BizException(401, "登录已过期");
        AuthContext.set(u);
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest req,
                                @NonNull HttpServletResponse res,
                                @NonNull Object handler, Exception ex) {
        AuthContext.clear();
    }

    private String extractToken(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h != null && h.startsWith("Bearer ")) return h.substring(7).trim();
        String q = req.getParameter("token");
        return (q == null || q.isBlank()) ? null : q.trim();
    }
}
