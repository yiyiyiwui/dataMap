package com.chinadata.controller;

import com.chinadata.common.R;
import com.chinadata.dto.LoginDTO;
import com.chinadata.security.AuthContext;
import com.chinadata.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<?> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }

    @GetMapping("/me")
    public R<?> me() {
        var u = AuthContext.get();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", u.getId());
        r.put("username", u.getUsername());
        r.put("displayName", u.getDisplayName());
        r.put("role", u.getRole());
        return R.ok(r);
    }
}
