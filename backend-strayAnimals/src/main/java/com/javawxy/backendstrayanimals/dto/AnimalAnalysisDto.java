package com.javawxy.backendstrayanimals.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * DTO for animal analysis information
 */
@Data
public class AnimalAnalysisDto {

    @JsonProperty("species_and_breed")
    private String speciesAndBreed;

    @JsonProperty("age_and_size")
    private String ageAndSize;

    @JsonProperty("health_condition")
    private String healthCondition;

    @JsonProperty("behavior_prediction")
    private String behaviorPrediction;
}
