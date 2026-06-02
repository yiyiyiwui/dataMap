package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ranking_item")
public class RankingItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long categoryId;
    private String regionAdcode;
    private Integer rankNo;
    private String name;
    private Double score;
    private String unit;
    private String description;
    private String linkAdcode;
    private Integer sortOrder;
}
