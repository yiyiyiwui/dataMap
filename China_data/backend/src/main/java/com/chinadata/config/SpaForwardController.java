package com.chinadata.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA 路由兜底:除 /api/、/msg/、/assets/ 以外的路径都转发到 index.html。
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/",
            "/country-structure", "/country-structure/**",
            "/ranking", "/ranking/**",
            "/history", "/history/**",
            "/admin", "/admin/**"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
