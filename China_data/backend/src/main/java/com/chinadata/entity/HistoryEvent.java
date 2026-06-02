package com.chinadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("history_event")
public class HistoryEvent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String regionAdcode;
    private Integer year;
    private String title;
    private String summary;
    private Integer sortOrder;
}
