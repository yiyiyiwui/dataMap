package com.chinadata.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RankingCategoryDTO {
    private Long id;
    @NotBlank
    private String code;
    @NotBlank
    private String name;
    private String icon;
    private String description;
    private Integer sortOrder;
}
