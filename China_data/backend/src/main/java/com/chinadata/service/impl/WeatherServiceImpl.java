package com.chinadata.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.chinadata.config.AppProperties;
import com.chinadata.dto.WeatherDTO;
import com.chinadata.entity.Node;
import com.chinadata.mapper.NodeMapper;
import com.chinadata.service.WeatherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherServiceImpl implements WeatherService {

    private final AppProperties props;
    private final NodeMapper nodeMapper;

    /** 省级行政区中心经纬度 + 名称(WGS84) */
    private static final Map<String, double[]> CENTERS = new LinkedHashMap<>();
    private static final Map<String, String> NAMES = new LinkedHashMap<>();
    static {
        put("110000", "北京市",         116.405, 39.904);
        put("120000", "天津市",         117.190, 39.125);
        put("130000", "河北省",         114.502, 38.045);
        put("140000", "山西省",         112.549, 37.857);
        put("150000", "内蒙古",         111.751, 40.842);
        put("210000", "辽宁省",         123.430, 41.835);
        put("220000", "吉林省",         125.325, 43.886);
        put("230000", "黑龙江省",       126.642, 45.756);
        put("310000", "上海市",         121.473, 31.230);
        put("320000", "江苏省",         118.767, 32.041);
        put("330000", "浙江省",         120.153, 30.287);
        put("340000", "安徽省",         117.283, 31.861);
        put("350000", "福建省",         119.296, 26.074);
        put("360000", "江西省",         115.892, 28.676);
        put("370000", "山东省",         117.000, 36.665);
        put("410000", "河南省",         113.625, 34.746);
        put("420000", "湖北省",         114.298, 30.584);
        put("430000", "湖南省",         112.984, 28.112);
        put("440000", "广东省",         113.280, 23.125);
        put("450000", "广西",           108.327, 22.815);
        put("460000", "海南省",         110.349, 20.017);
        put("500000", "重庆市",         106.504, 29.533);
        put("510000", "四川省",         104.066, 30.572);
        put("520000", "贵州省",         106.713, 26.578);
        put("530000", "云南省",         102.712, 25.040);
        put("540000", "西藏",           91.117,  29.647);
        put("610000", "陕西省",         108.948, 34.263);
        put("620000", "甘肃省",         103.823, 36.058);
        put("630000", "青海省",         101.778, 36.617);
        put("640000", "宁夏",           106.278, 38.467);
        put("650000", "新疆",           87.617,  43.793);
        put("710000", "台湾省",         121.520, 25.030);
        put("810000", "香港",           114.173, 22.320);
        put("820000", "澳门",           113.550, 22.198);
    }
    private static void put(String adcode, String name, double lng, double lat) {
        CENTERS.put(adcode, new double[]{lng, lat});
        NAMES.put(adcode, name);
    }

    /** key=adcode,value={dto, expireAt(ms)} */
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private record CacheEntry(WeatherDTO dto, long expireAt) {}

    @Override
    public WeatherDTO getByAdcode(String adcode) {
        if (adcode == null || adcode.isBlank()) adcode = "100000";
        CacheEntry hit = cache.get(adcode);
        long now = System.currentTimeMillis();
        if (hit != null && hit.expireAt > now) return hit.dto;

        WeatherDTO d = fetch(adcode);
        long ttl = Math.max(10, props.getWeather().getCacheTtlSeconds()) * 1000L;
        cache.put(adcode, new CacheEntry(d, now + ttl));
        return d;
    }

    @Override
    public List<WeatherDTO> getOverview() {
        List<WeatherDTO> r = new ArrayList<>();
        for (String adcode : CENTERS.keySet()) r.add(getByAdcode(adcode));
        return r;
    }

    /** 解析 adcode 对应的位置信息(优先 node 表;否则按 adcode 前 2 位回退到省级中心) */
    private LocInfo resolveLocation(String adcode) {
        // 1. node 表里若有坐标 + 名称,直接用
        try {
            Node n = nodeMapper.selectById(adcode);
            if (n != null) {
                double lng = parseD(n.getLng());
                double lat = parseD(n.getLat());
                if (!Double.isNaN(lng) && !Double.isNaN(lat) && lng != 0 && lat != 0) {
                    return new LocInfo(adcode, n.getName(), lng, lat);
                }
                // 节点存在但没坐标 → 至少把名字带上,坐标再回退
                String fallbackName = n.getName();
                double[] c = fallbackCenter(adcode);
                return new LocInfo(adcode, fallbackName, c[0], c[1]);
            }
        } catch (Exception ignored) {}

        // 2. 内置 CENTERS 直接命中(34 个省级)
        if (CENTERS.containsKey(adcode)) {
            double[] c = CENTERS.get(adcode);
            return new LocInfo(adcode, NAMES.get(adcode), c[0], c[1]);
        }

        // 3. 按 adcode 前 2 位回退到省级中心(地级市/区县 adcode 都以省码开头)
        double[] c = fallbackCenter(adcode);
        String name = NAMES.getOrDefault(adcode, adcode);
        return new LocInfo(adcode, name, c[0], c[1]);
    }

    private double[] fallbackCenter(String adcode) {
        if (adcode != null && adcode.length() >= 2) {
            String provCode = adcode.substring(0, 2) + "0000";
            double[] c = CENTERS.get(provCode);
            if (c != null) return c;
        }
        return new double[]{116.4, 39.9};
    }

    private static double parseD(String s) {
        if (s == null || s.isBlank()) return Double.NaN;
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return Double.NaN; }
    }

    private record LocInfo(String adcode, String name, double lng, double lat) {}

    private WeatherDTO fetch(String adcode) {
        LocInfo loc = resolveLocation(adcode);
        String provider = String.valueOf(props.getWeather().getProvider()).toLowerCase();
        String apiKey = props.getWeather().getApiKey();
        boolean hasKey = apiKey != null && !apiKey.isBlank();

        try {
            if ("open-meteo".equals(provider) || "openmeteo".equals(provider)) {
                return fetchOpenMeteo(loc);                          // 无需 key
            }
            if ("openweather".equals(provider) && hasKey) return fetchOpenWeather(loc, apiKey);
            if ("qweather".equals(provider)    && hasKey) return fetchQWeather(loc, apiKey);
        } catch (Exception e) {
            log.warn("[weather] fetch from {} failed for {}: {}", provider, adcode, e.toString());
        }
        // 兜底:mock(provider=mock 或 真实 API 失败时)
        return mockLoc(loc);
    }

    /* ---------- Open-Meteo(默认,免费,无需 key)---------- */
    private WeatherDTO fetchOpenMeteo(LocInfo loc) throws Exception {
        String url = props.getWeather().getOpenMeteoUrl()
                .replace("{lat}", String.valueOf(loc.lat))
                .replace("{lon}", String.valueOf(loc.lng));
        String body = httpGet(url);
        JSONObject root = JSON.parseObject(body);
        JSONObject cur = root.getJSONObject("current");
        if (cur == null) throw new RuntimeException("open-meteo: empty current");

        WeatherDTO d = baseDTO(loc);
        d.setTemp(cur.getDouble("temperature_2m"));
        d.setFeelsLike(cur.getDouble("apparent_temperature"));
        Integer h = cur.getInteger("relative_humidity_2m");
        d.setHumidity(h);
        d.setWindSpeed(cur.getDouble("wind_speed_10m"));
        int code = cur.getIntValue("weather_code");
        Integer dir = cur.getInteger("wind_direction_10m");
        d.setWeather(weatherTextFromWmo(code));
        d.setIcon(emojiFromWmo(code));
        d.setWindDir(dir != null ? windDirFromDeg(dir) : null);
        d.setSource("open-meteo");
        return d;
    }

    /* ---------- OpenWeatherMap ---------- */
    private WeatherDTO fetchOpenWeather(LocInfo loc, String key) throws Exception {
        String url = props.getWeather().getOpenweatherUrl()
                .replace("{lat}", String.valueOf(loc.lat))
                .replace("{lon}", String.valueOf(loc.lng))
                .replace("{key}", key);
        String body = httpGet(url);
        JSONObject j = JSON.parseObject(body);
        WeatherDTO d = baseDTO(loc);
        d.setTemp(j.getJSONObject("main").getDouble("temp"));
        d.setFeelsLike(j.getJSONObject("main").getDouble("feels_like"));
        d.setHumidity(j.getJSONObject("main").getInteger("humidity"));
        d.setWindSpeed(j.getJSONObject("wind").getDouble("speed"));
        d.setWeather(j.getJSONArray("weather").getJSONObject(0).getString("description"));
        d.setIcon(emojiOf(j.getJSONArray("weather").getJSONObject(0).getString("main")));
        d.setSource("openweather");
        return d;
    }

    /* ---------- 和风天气 ---------- */
    private WeatherDTO fetchQWeather(LocInfo loc, String key) throws Exception {
        String url = props.getWeather().getQweatherUrl()
                .replace("{lat}", String.valueOf(loc.lat))
                .replace("{lon}", String.valueOf(loc.lng))
                .replace("{key}", key);
        String body = httpGet(url);
        JSONObject j = JSON.parseObject(body).getJSONObject("now");
        if (j == null) throw new RuntimeException("qweather empty");
        WeatherDTO d = baseDTO(loc);
        d.setTemp(j.getDouble("temp"));
        d.setFeelsLike(j.getDouble("feelsLike"));
        d.setHumidity(j.getInteger("humidity"));
        d.setWindSpeed(j.getDouble("windSpeed"));
        d.setWindDir(j.getString("windDir"));
        d.setWeather(j.getString("text"));
        d.setIcon(emojiOfText(j.getString("text")));
        d.setSource("qweather");
        return d;
    }

    private String httpGet(String url) throws Exception {
        HttpClient c = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).build();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> resp = c.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) throw new RuntimeException("HTTP " + resp.statusCode());
        return resp.body();
    }

    /* ---------- mock ---------- */
    private WeatherDTO mockLoc(LocInfo loc) {
        WeatherDTO d = baseDTO(loc);

        // 基于 adcode 哈希 + 30s 时间种子的稳定伪随机
        long seed = (long) loc.adcode.hashCode()
                + System.currentTimeMillis() / 1000L / 30L;
        Random r = new Random(seed);

        // 根据纬度大致定基温:纬度越高越冷
        double baseTemp = 28 - (loc.lat - 20) * 0.8;
        d.setTemp(Math.round((baseTemp + (r.nextDouble() - 0.5) * 6) * 10.0) / 10.0);
        d.setFeelsLike(d.getTemp() + Math.round((r.nextDouble() - 0.5) * 4 * 10.0) / 10.0);
        d.setHumidity(40 + r.nextInt(40));
        d.setWindSpeed(Math.round(r.nextDouble() * 8 * 10.0) / 10.0);
        String[] dirs = {"东风", "南风", "西风", "北风", "东南风", "西南风", "东北风", "西北风"};
        d.setWindDir(dirs[r.nextInt(dirs.length)]);

        String[] options;
        if (loc.lat > 40) options = new String[]{"晴", "多云", "阴", "小雪"};
        else if (loc.lat > 30) options = new String[]{"晴", "多云", "阴", "小雨"};
        else options = new String[]{"晴", "多云", "雷阵雨", "小雨"};
        String w = options[r.nextInt(options.length)];
        d.setWeather(w);
        d.setIcon(emojiOfText(w));
        d.setSource("mock");
        return d;
    }

    private WeatherDTO baseDTO(LocInfo loc) {
        WeatherDTO d = new WeatherDTO();
        d.setAdcode(loc.adcode);
        d.setCity(loc.name != null ? loc.name : loc.adcode);
        d.setLng(loc.lng); d.setLat(loc.lat);
        d.setUpdatedAt(System.currentTimeMillis());
        return d;
    }

    private static String emojiOf(String main) {
        if (main == null) return "🌤";
        return switch (main) {
            case "Clear" -> "☀️";
            case "Clouds" -> "⛅";
            case "Rain", "Drizzle" -> "🌧";
            case "Thunderstorm" -> "⛈";
            case "Snow" -> "❄️";
            case "Mist", "Fog", "Haze" -> "🌫";
            default -> "🌤";
        };
    }

    /* ---------- WMO weather_code 映射(Open-Meteo) ---------- */
    private static String weatherTextFromWmo(int code) {
        return switch (code) {
            case 0 -> "晴";
            case 1 -> "晴间多云";
            case 2 -> "多云";
            case 3 -> "阴";
            case 45, 48 -> "雾";
            case 51 -> "小毛毛雨";
            case 53 -> "毛毛雨";
            case 55 -> "大毛毛雨";
            case 56, 57 -> "冻雨";
            case 61 -> "小雨";
            case 63 -> "中雨";
            case 65 -> "大雨";
            case 66, 67 -> "冻雨";
            case 71 -> "小雪";
            case 73 -> "中雪";
            case 75 -> "大雪";
            case 77 -> "雪粒";
            case 80 -> "阵雨";
            case 81 -> "强阵雨";
            case 82 -> "暴雨";
            case 85, 86 -> "阵雪";
            case 95 -> "雷暴";
            case 96, 99 -> "雷暴伴冰雹";
            default -> "未知";
        };
    }

    private static String emojiFromWmo(int code) {
        if (code == 0) return "☀️";
        if (code == 1) return "🌤";
        if (code == 2) return "⛅";
        if (code == 3) return "☁️";
        if (code == 45 || code == 48) return "🌫";
        if (code >= 51 && code <= 57) return "🌦";
        if (code >= 61 && code <= 67) return "🌧";
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 80 && code <= 82) return "🌦";
        if (code == 85 || code == 86) return "🌨";
        if (code == 95 || code == 96 || code == 99) return "⛈";
        return "🌤";
    }

    /** 风向角度(度,0=北,顺时针)→ 中文 */
    private static String windDirFromDeg(int deg) {
        // 把负角度/超过 360 的角度归一
        int d = ((deg % 360) + 360) % 360;
        if (d < 23 || d >= 338) return "北风";
        if (d < 68)  return "东北风";
        if (d < 113) return "东风";
        if (d < 158) return "东南风";
        if (d < 203) return "南风";
        if (d < 248) return "西南风";
        if (d < 293) return "西风";
        return "西北风";
    }

    private static String emojiOfText(String t) {
        if (t == null) return "🌤";
        if (t.contains("雷")) return "⛈";
        if (t.contains("雪")) return "❄️";
        if (t.contains("雨")) return "🌧";
        if (t.contains("阴")) return "☁️";
        if (t.contains("云")) return "⛅";
        if (t.contains("晴")) return "☀️";
        if (t.contains("雾") || t.contains("霾")) return "🌫";
        return "🌤";
    }
}
