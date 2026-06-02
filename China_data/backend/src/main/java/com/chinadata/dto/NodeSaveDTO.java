package com.chinadata.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class NodeSaveDTO {
    private String adcode;             // 可空(新建时)
    @NotBlank
    private String parentAdcode;
    @NotBlank
    private String name;
    private Integer level;
    private String lng;
    private String lat;
    private Map<String, Object> info;
    private Map<String, List<Map<String, Object>>> categories;
    private List<Map<String, Object>> photos;
}
