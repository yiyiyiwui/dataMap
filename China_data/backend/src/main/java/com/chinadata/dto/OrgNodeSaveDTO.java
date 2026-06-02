package com.chinadata.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class OrgNodeSaveDTO {
    private Long id;
    /** 新建时必填;更新时可空(表示不改) */
    private String treeType;
    private Long parentId;
    /** 新建时必填;更新时可空(表示不改) */
    private String name;
    private String title;
    private String description;
    /** node / category / data — 默认 node */
    private String nodeType;
    private String photo;
    /** 1 = 容器节点(其下挂分类) */
    private Boolean hasCategories;
    /** data 行的字段 KV */
    private Map<String, String> extras;
    /** category 节点的字段定义 */
    private List<OrgNodeDTO.FieldDef> fields;
    private Integer sortOrder;
}
