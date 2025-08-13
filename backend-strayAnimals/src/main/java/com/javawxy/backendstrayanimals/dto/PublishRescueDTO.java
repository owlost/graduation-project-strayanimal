package com.javawxy.backendstrayanimals.dto;

import lombok.Data;

/**
 * 发布救助信息的请求DTO
 */
@Data
public class PublishRescueDTO {
    
    private String title;
    
    private String description;
    
    private String locationText;
    
    private Double longitude;
    
    private Double latitude;
    
    private String contactInfo;
    
    private String aiAnalysisResult;
    
    private String emergencyLevel;
    
    private String animalSpecies;
    
    private Integer imageId; // 上传的图片ID
}
