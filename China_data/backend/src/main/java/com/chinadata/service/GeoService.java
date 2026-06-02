package com.chinadata.service;

public interface GeoService {
    /** 取 GeoJSON 字符串(命中缓存或回源高德) */
    String getGeoJson(String adcode);
}
