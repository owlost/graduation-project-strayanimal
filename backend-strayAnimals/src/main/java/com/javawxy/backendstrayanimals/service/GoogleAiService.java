package com.javawxy.backendstrayanimals.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Google AI服务 - 使用HTTP直接调用API
 */
@Slf4j
@Service
public class GoogleAiService {
    // API Key 
    @Value("${google.api.key}")
    private String apiKey;

    // These values are needed for the VertexAI client
    @Value("${google.project.id}")
    private String projectId;
    @Value("${google.location}")
    private String location;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Analyze rescue image using Gemini API with optimized configuration
     */
    public String analyzeRescueImage(byte[] imageBytes, String userDescription) {
        try {
            log.info("Starting Gemini API analysis...");
            
            // Build optimized prompt inspired by Gemini 2.5 best practices
            String prompt = buildDirectAnalysisPrompt(userDescription);
            
            // Call Gemini API with enhanced configuration
            return callGeminiWithOptimizedConfig(imageBytes, prompt);
            
        } catch (Exception e) {
            log.error("Gemini AI analysis failed", e);
            throw new RuntimeException("AI analysis failed: " + e.getMessage());
        }
    }

    /**
     * Call Gemini API using official REST API format from documentation
     */
    private String callGeminiWithOptimizedConfig(byte[] imageBytes, String prompt) throws Exception {
        // Use Gemini 2.5 Flash as recommended in docs
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
        
        // Convert image to Base64
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        
        // Build request following official REST API format
        Map<String, Object> request = new HashMap<>();
        
        // System instruction (official format from docs)
        Map<String, Object> systemInstruction = new HashMap<>();
        Map<String, Object> systemPart = new HashMap<>();
        systemPart.put("text", "You are a professional animal welfare consultant. Always distinguish between lost pets and stray animals needing rescue.");
        systemInstruction.put("parts", new Object[]{systemPart});
        request.put("system_instruction", systemInstruction);
        
        // Contents array with text and image parts (official multimodal format)
        Map<String, Object> content = new HashMap<>();
        
        // Text part
        Map<String, Object> textPart = new HashMap<>();
        textPart.put("text", prompt);
        
        // Image part (official inline_data format)
        Map<String, Object> imagePart = new HashMap<>();
        Map<String, Object> inlineData = new HashMap<>();
        inlineData.put("mime_type", "image/jpeg");
        inlineData.put("data", base64Image);
        imagePart.put("inline_data", inlineData);
        
        // Combine parts
        content.put("parts", new Object[]{textPart, imagePart});
        request.put("contents", new Object[]{content});
        
        // Generation config (official format with thinking disabled for faster response)
        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", 0.1);
        generationConfig.put("responseMimeType", "application/json");
        
        // Disable thinking for faster response (from docs)
        Map<String, Object> thinkingConfig = new HashMap<>();
        thinkingConfig.put("thinkingBudget", 0);
        generationConfig.put("thinkingConfig", thinkingConfig);
        
        request.put("generationConfig", generationConfig);
        
        // Send HTTP request with official headers
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost(url);
            httpPost.setHeader("x-goog-api-key", apiKey);  // Official header format
            httpPost.setHeader("Content-Type", "application/json");
            
            String jsonRequest = objectMapper.writeValueAsString(request);
            log.info("Sending request to Gemini 2.5 Flash API...");
            httpPost.setEntity(new StringEntity(jsonRequest, "UTF-8"));
            
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                HttpEntity entity = response.getEntity();
                String responseBody = EntityUtils.toString(entity);
                
                if (response.getStatusLine().getStatusCode() != 200) {
                    throw new RuntimeException("Gemini API call failed: " + responseBody);
                }
                
                log.info("Gemini 2.5 Flash API call successful");
                return parseGeminiResponse(responseBody);
            }
        }
    }

    /**
     * 构建简化的动物分析提示词 - 只关注核心识别功能
     */
    private String buildDirectAnalysisPrompt(String userDescription) {
        return String.format("""
            You are an animal identification expert. Analyze this image and provide essential information for animal rescue volunteers.
            
            User description: %s
            
            Focus on these core aspects only:
            1. Animal identification (species, breed if recognizable)
            2. Health assessment (healthy/injured/sick)
            3. Urgency level (Lost Pet/Low/Moderate/High/Critical)
            4. Essential immediate actions (max 3)
            
            Return ONLY this simplified JSON format:
            {
                "animal_type": "Species and breed (e.g., 'Domestic Cat - Orange Tabby' or 'Mixed Breed Dog')",
                "health_status": "Brief health assessment (e.g., 'Appears healthy', 'Injured - visible wounds', 'Malnourished')",
                "urgency_level": "Lost Pet - Find Owner / Low Priority / Moderate Emergency / High Emergency / Life Critical",
                "immediate_actions": [
                    "Most important action",
                    "Second priority action",
                    "Third priority action"
                ]
            }
            
            Keep responses concise and practical for volunteer rescuers.
            """, userDescription != null ? userDescription : "Found a stray animal that needs help");
    }
    

    /**
     * Parse Gemini API response to extract JSON content
     */
    private String parseGeminiResponse(String responseBody) throws Exception {
        JsonNode rootNode = objectMapper.readTree(responseBody);
        JsonNode candidates = rootNode.get("candidates");
        
        if (candidates != null && candidates.isArray() && candidates.size() > 0) {
            JsonNode candidate = candidates.get(0);
            JsonNode content = candidate.get("content");
            if (content != null) {
                JsonNode parts = content.get("parts");
                if (parts != null && parts.isArray() && parts.size() > 0) {
                    JsonNode part = parts.get(0);
                    String text = part.get("text").asText();
                    
                    log.info("AI response text: {}", text);
                    
                    // Extract JSON part from response
                    int jsonStart = text.indexOf("{");
                    int jsonEnd = text.lastIndexOf("}");
                    if (jsonStart >= 0 && jsonEnd > jsonStart) {
                        String jsonResult = text.substring(jsonStart, jsonEnd + 1);
                        log.info("Extracted JSON: {}", jsonResult);
                        
                        // Validate JSON format
                        try {
                            objectMapper.readTree(jsonResult);
                            return jsonResult;
                        } catch (Exception e) {
                            log.warn("JSON parsing failed, returning original text", e);
                            return text;
                        }
                    }
                    
                    return text;
                }
            }
        }
        
        throw new RuntimeException("Unable to parse Gemini API response");
    }
}
