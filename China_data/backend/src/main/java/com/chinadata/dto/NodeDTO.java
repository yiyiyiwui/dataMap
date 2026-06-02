package com.chinadata.dto;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class NodeDTO {
    private String adcode;
    private String parentAdcode;
    private String name;
    private Integer level;
    private String lng;
    private String lat;
    private Map<String, Object> info = new LinkedHashMap<>();
    private Map<String, List<Map<String, Object>>> categories = new LinkedHashMap<>();
    private List<Map<String, Object>> photos = new java.util.ArrayList<>();
    private Integer sortOrder;
    /** 仅 tree 接口使用,儿子节点 */
    private Map<String, NodeDTO> children;
}
