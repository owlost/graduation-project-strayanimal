package com.javawxy.backendstrayanimals.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 简化的动物分析结果DTO - 只保留核心功能
 */
@Data
public class SimpleAnimalAnalysisDto {

    @JsonProperty("animal_type")
    private String animalType;

    @JsonProperty("health_status")
    private String healthStatus;

    @JsonProperty("urgency_level")
    private String urgencyLevel;

    @JsonProperty("immediate_actions")
    private List<String> immediateActions;
}
