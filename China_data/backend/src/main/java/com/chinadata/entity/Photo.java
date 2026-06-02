package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("photo")
public class Photo {
    @TableId(type = IdType.INPUT)
    private String filename;
    private String originalName;
    private Long size;
    private String mime;
    private Long createdAt;
}
