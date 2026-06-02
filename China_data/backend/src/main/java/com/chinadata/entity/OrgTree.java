package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_tree")
public class OrgTree {
    @TableId(type = IdType.INPUT)
    private String code;
    private String name;
    private String icon;
    private String description;
    private Integer sortOrder;
    private Long createdAt;
    private Long updatedAt;
}
