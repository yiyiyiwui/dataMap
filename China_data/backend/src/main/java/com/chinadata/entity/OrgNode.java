package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_node")
public class OrgNode {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String treeType;          // gov / person
    private Long parentId;
    private String name;
    private String title;
    private String description;
    private String nodeType;          // category / entity
    private String regionAdcode;
    private String linkUrl;
    private String icon;
    private String photo;
    private String birthDate;
    private String phone;
    private String email;
    private String address;
    private String purpose;
    private String unitType;
    private String parentDept;
    private String adminLevel;
    private String jurisdiction;
    /** 自定义字段(JSON 字符串,key→value) */
    private String extraJson;
    /** 分类节点专用:字段定义 JSON 数组,元素 = {"name":"名字","hidden":false} */
    private String fieldsJson;
    /** 1 = 该节点是"容器节点",其下挂分类(category) */
    private Integer hasCategories;
    private Integer sortOrder;
    private Long createdAt;
    private Long updatedAt;
}
