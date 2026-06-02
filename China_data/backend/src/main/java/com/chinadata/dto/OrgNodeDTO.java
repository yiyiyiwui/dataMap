package com.chinadata.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class OrgNodeDTO {
    private Long id;
    private String treeType;
    private Long parentId;
    private String name;
    private String title;
    private String description;
    /** node(普通节点) / category(容器节点下的分类) / data(分类里的数据行) */
    private String nodeType;
    private String regionAdcode;
    private String linkUrl;
    private String icon;
    private String photo;
    /** 1 = 这是一个"容器节点",其下挂的是 category */
    private Boolean hasCategories;
    /** 自定义字段 KV(主要给 data 行用,key=字段名,value=填的值) */
    private Map<String, String> extras = new LinkedHashMap<>();
    /** category 节点的字段定义 */
    private List<FieldDef> fields = new ArrayList<>();
    private Integer sortOrder;
    private List<OrgNodeDTO> children = new ArrayList<>();

    @Data
    public static class FieldDef {
        private String name;
        private Boolean hidden;
    }
}
