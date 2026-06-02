package com.chinadata.dto;

import lombok.Data;

@Data
public class WeatherDTO {
    private String adcode;
    private String city;
    private Double lng;
    private Double lat;
    /** 温度(摄氏度) */
    private Double temp;
    /** 体感温度 */
    private Double feelsLike;
    /** 天气短描述,如"晴" */
    private String weather;
    /** 天气 emoji 图标 */
    private String icon;
    /** 湿度 % */
    private Integer humidity;
    /** 风向描述 */
    private String windDir;
    /** 风速 m/s */
    private Double windSpeed;
    /** 数据更新时间(毫秒) */
    private Long updatedAt;
    /** 数据来源:mock/openweather/qweather */
    private String source;
}
