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
            // transfer img to byte
            byte[] imageBytes = file.getBytes();

            // user description
            //TODO: get description from frontend user input , should be passed from param
            String userDescription = "........";

            try {
                // Call Google AI service for analysis
                String aiResultJsonString = googleAiService.analyzeRescueImage(imageBytes, userDescription);
                // format response
                String cleaned = cleanModelJson(aiResultJsonString);
                System.out.println("这是清理过多余文本的结果------------:" + cleaned);
                // transfer json to java class
                SimpleAnimalAnalysisDto aiResponse = objectMapper.readValue(cleaned, SimpleAnimalAnalysisDto.class);
                // Build simplified result
                Map<String, Object> analysisResult = new HashMap<>();
                //  analysis data
                analysisResult.put("animal_type", aiResponse.getAnimalType() != null ? aiResponse.getAnimalType() : "Unknown");
                analysisResult.put("health_status", aiResponse.getHealthStatus() != null ? aiResponse.getHealthStatus() : "Unknown");
                analysisResult.put("urgency_level", aiResponse.getUrgencyLevel() != null ? aiResponse.getUrgencyLevel() : "Moderate(?) Emergency");
                analysisResult.put("immediate_actions", aiResponse.getImmediateActions() != null ? aiResponse.getImmediateActions() : new ArrayList<>());
                analysisResult.put("analysisTime", System.currentTimeMillis());
                return Result.ok(analysisResult);
            } catch (Exception e) {
                log.error("AI response parsing failed", e);
                return Result.fail("AI response parsing failed");
            }

        } catch (Exception e) {
            return Result.fail("AI analysis failed: " + e.getMessage());
        }
    }

    /**
     * ai-generated: chatgpt 2025-08-24
     */
    private String cleanModelJson(String text) {
        if (text == null) return "";
        String s = text.trim();
        // remove start ```json or ```
        if (s.startsWith("```")) {
            s = s.replaceFirst("^```[a-zA-Z]*\\s*", "");
            s = s.replaceFirst("\\s*```\\s*$", "");
        }
        s = s.trim();
        // try to extract the first { to the last } between
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start >= 0 && end > start) {
            s = s.substring(start, end + 1);
        }
        return s.trim();
    }

}