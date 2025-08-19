package com.javawxy.backendstrayanimals.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.GoogleAiService;
import com.javawxy.backendstrayanimals.service.IAIAnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import com.javawxy.backendstrayanimals.dto.SimpleAnimalAnalysisDto;

@Slf4j
@Service
public class AIAnalysisServiceImpl implements IAIAnalysisService {

    @Autowired
    private GoogleAiService googleAiService;
// JSON translator
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Result analyzeAnimalImage(MultipartFile file) {
        try {

            // transfer to byte
            byte[] imageBytes = file.getBytes();

            // user description
            //TODO: get description from frontend user input
            String userDescription = "xxx";

            try {
                // Call Google AI service for analysis
                String aiResultJsonString = googleAiService.analyzeRescueImage(imageBytes, userDescription);

                // Parse simplified JSON response
                SimpleAnimalAnalysisDto aiResponse = objectMapper.readValue(aiResultJsonString, SimpleAnimalAnalysisDto.class);
                log.info("AI response parsed successfully: {}", aiResponse);

                // Build simplified result
                Map<String, Object> analysisResult = new HashMap<>();
                
                // Core analysis data
                analysisResult.put("animal_type", aiResponse.getAnimalType() != null ? aiResponse.getAnimalType() : "Unknown Animal");
                analysisResult.put("health_status", aiResponse.getHealthStatus() != null ? aiResponse.getHealthStatus() : "Status Unknown");
                analysisResult.put("urgency_level", aiResponse.getUrgencyLevel() != null ? aiResponse.getUrgencyLevel() : "Moderate Emergency");
                analysisResult.put("immediate_actions", aiResponse.getImmediateActions() != null ? aiResponse.getImmediateActions() : new ArrayList<>());

                // Create simplified tags for compatibility
                List<Map<String, Object>> tags = createSimpleTags(aiResponse);
                analysisResult.put("tags", tags);
                
                // Create simplified details for compatibility
                Map<String, String> details = new HashMap<>();
                details.put("animal_type", aiResponse.getAnimalType());
                details.put("health_status", aiResponse.getHealthStatus());
                details.put("urgency_level", aiResponse.getUrgencyLevel());
                analysisResult.put("details", details);
                
                // Keep compatibility fields
                analysisResult.put("suggestions", aiResponse.getImmediateActions());
                analysisResult.put("analysisTime", System.currentTimeMillis());

                log.info("Google AI analysis completed successfully");
                return Result.ok(analysisResult);
                
            } catch (Exception e) {
                log.error("Google AI调用失败", e);
                return Result.fail("AI分析失败：" + e.getMessage());
            }
            
        } catch (Exception e) {
            log.error("AI图像分析失败", e);
            return Result.fail("AI分析失败：" + e.getMessage());
        }
    }

    /**
     * 创建简化的标签用于兼容性
     */
    private List<Map<String, Object>> createSimpleTags(SimpleAnimalAnalysisDto aiResponse) {
        List<Map<String, Object>> tags = new ArrayList<>();
        
        // 动物类型标签
        if (aiResponse.getAnimalType() != null && !aiResponse.getAnimalType().isEmpty()) {
            tags.add(createTag(aiResponse.getAnimalType(), 0.90f));
        }
        
        // 紧急程度标签
        if (aiResponse.getUrgencyLevel() != null && !aiResponse.getUrgencyLevel().isEmpty()) {
            tags.add(createTag(aiResponse.getUrgencyLevel(), 0.95f));
        }
        
        // 健康状况标签
        if (aiResponse.getHealthStatus() != null && !aiResponse.getHealthStatus().isEmpty()) {
            tags.add(createTag("Health: " + aiResponse.getHealthStatus(), 0.85f));
        }
        
        return tags;
    }
    
    private Map<String, Object> createTag(String label, float confidence) {
        Map<String, Object> tag = new HashMap<>();
        tag.put("label", label);
        tag.put("confidence", confidence);
        return tag;
    }

}