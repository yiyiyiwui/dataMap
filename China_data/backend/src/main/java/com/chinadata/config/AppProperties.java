package com.chinadata.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "china-data")
public class AppProperties {

    private Storage storage = new Storage();
    private Geo geo = new Geo();
    private Security security = new Security();
    private Weather weather = new Weather();

    @Data
    public static class Storage {
        private String photoDir = "../data/photos";
    }

    @Data
    public static class Geo {
        private String upstream = "https://geo.datav.aliyun.com/areas_v3/bound/{adcode}_full.json";
        private int timeoutSeconds = 15;
    }

    @Data
    public static class Weather {
        /** open-meteo(默认,免费免 key) / openweather / qweather / mock */
        private String provider = "open-meteo";
        /** API Key,open-meteo 不需要;openweather / qweather 必填 */
        private String apiKey = "";
        /** 缓存 TTL(秒),低于该值的请求直接命中缓存 */
        private int cacheTtlSeconds = 60;
        /** Open-Meteo Forecast 接口(免费、无需 key,数据源 DWD/NOAA) */
        private String openMeteoUrl =
            "https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m" +
            "&wind_speed_unit=ms&timezone=Asia%2FShanghai";
        /** OpenWeatherMap 接口模板(只在 provider=openweather 时用) */
        private String openweatherUrl =
            "https://api.openweathermap.org/data/2.5/weather?lat={lat}&lon={lon}&appid={key}&lang=zh_cn&units=metric";
        /** 和风天气接口模板(只在 provider=qweather 时用) */
        private String qweatherUrl =
            "https://devapi.qweather.com/v7/weather/now?location={lon},{lat}&key={key}&lang=zh";
    }

    @Data
    public static class Security {
        private Jwt jwt = new Jwt();
        private DefaultAdmin defaultAdmin = new DefaultAdmin();

        @Data
        public static class Jwt {
            private String secret;
            private long expireSeconds = 604800;
        }

        @Data
        public static class DefaultAdmin {
            private String username = "admin";
            private String password = "admin123";
        }
    }
}
