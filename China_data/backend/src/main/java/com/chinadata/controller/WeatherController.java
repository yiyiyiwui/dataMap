package com.chinadata.controller;

import com.chinadata.dto.WeatherDTO;
import com.chinadata.service.WeatherService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    /** 单地区天气;adcode 缺省取 "100000"(全国) */
    @GetMapping
    public WeatherDTO one(@RequestParam(defaultValue = "100000") String adcode) {
        return weatherService.getByAdcode(adcode);
    }

    /** 主要省份一览(用于首页大屏面板 + 地图上的天气图标) */
    @GetMapping("/overview")
    public List<WeatherDTO> overview() {
        return weatherService.getOverview();
    }
}
