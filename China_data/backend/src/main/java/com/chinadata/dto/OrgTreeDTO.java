package com.chinadata.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OrgTreeDTO {
    /** 内部 code(create 时必填,update 用作定位) */
    @NotBlank
    private String code;
    @NotBlank
    private String name;
    private String icon;
    private String description;
    private Integer sortOrder;
}
