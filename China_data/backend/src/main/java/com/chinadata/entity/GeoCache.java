package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("geo_cache")
public class GeoCache {
    @TableId(type = IdType.INPUT)
    private String adcode;
    private String geoJson;
    private Long cachedAt;
}
