package com.chinadata.service.impl;

import com.chinadata.common.BizException;
import com.chinadata.config.AppProperties;
import com.chinadata.entity.GeoCache;
import com.chinadata.mapper.GeoCacheMapper;
import com.chinadata.service.GeoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeoServiceImpl implements GeoService {

    private final GeoCacheMapper geoCacheMapper;
    private final AppProperties props;

    @Override
    public String getGeoJson(String adcode) {
        GeoCache c = geoCacheMapper.selectById(adcode);
        if (c != null && c.getGeoJson() != null) return c.getGeoJson();

        String url = props.getGeo().getUpstream().replace("{adcode}", adcode);
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(props.getGeo().getTimeoutSeconds()))
                    .build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(props.getGeo().getTimeoutSeconds()))
                    .GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) throw new BizException(502, "远程 " + resp.statusCode());
            String body = resp.body();

            GeoCache nc = new GeoCache();
            nc.setAdcode(adcode);
            nc.setGeoJson(body);
            nc.setCachedAt(System.currentTimeMillis());
            if (c == null) geoCacheMapper.insert(nc);
            else geoCacheMapper.updateById(nc);
            return body;
        } catch (BizException e) { throw e; }
        catch (Exception e) {
            log.warn("[geo] fetch failed adcode={} err={}", adcode, e.toString());
            throw new BizException(502, "GeoJSON 加载失败:" + e.getMessage());
        }
    }
}
