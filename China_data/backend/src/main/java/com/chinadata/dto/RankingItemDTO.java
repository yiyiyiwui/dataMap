package com.chinadata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RankingItemDTO {
    private Long id;
    @NotNull
    private Long categoryId;
    private String regionAdcode;
    private Integer rankNo;
    @NotBlank
    private String name;
    private Double score;
    private String unit;
    private String description;
    private String linkAdcode;
    private Integer sortOrder;
}
