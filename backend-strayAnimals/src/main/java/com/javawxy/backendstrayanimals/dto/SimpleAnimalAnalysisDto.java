package com.javawxy.backendstrayanimals.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;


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
