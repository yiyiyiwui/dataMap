package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("node")
public class Node {
    @TableId(type = IdType.INPUT)
    private String adcode;
    private String parentAdcode;
    private String name;
    private Integer level;
    private String lng;
    private String lat;
    private String infoJson;
    private String categoriesJson;
    private String photosJson;
    private Integer sortOrder;
    private Long createdAt;
    private Long updatedAt;
}
