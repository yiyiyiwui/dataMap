package com.chinadata.service;

import com.chinadata.dto.WeatherDTO;

import java.util.List;

public interface WeatherService {

    /** 单地区天气(命中缓存或回源) */
    WeatherDTO getByAdcode(String adcode);

    /** 主要省份天气一览(用于首页大屏面板) */
    List<WeatherDTO> getOverview();
}
