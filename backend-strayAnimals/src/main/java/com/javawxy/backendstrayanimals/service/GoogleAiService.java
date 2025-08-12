package com.javawxy.backendstrayanimals.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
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
    
    @Value("${google.api.key}")
    private String apiKey;
    
    @Value("${google.project.id}")
    private String projectId;
    
    @Value("${google.location}")
    private String location;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 分析救助图片
     */
    public String analyzeRescueImage(byte[] imageBytes, String userDescription) {
        try {
            log.info("开始调用Gemini多模态API直接分析图片...");
            
            // 直接调用Gemini API进行图片分析
            String geminiResult = callGeminiWithImage(imageBytes, userDescription);
            return geminiResult;
            
        } catch (Exception e) {
            log.error("Gemini AI调用失败", e);
            throw new RuntimeException("AI分析失败: " + e.getMessage());
        }
    }
    
    /**
     * 直接调用Gemini API进行图片分析（多模态）
     */
    private String callGeminiWithImage(byte[] imageBytes, String userDescription) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash-latest:generateContent?key=" + apiKey;
        
        // 将图片转换为Base64
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        
        // 构建专门的救助分析提示词
        String prompt = buildDirectAnalysisPrompt(userDescription);
        log.info("构建的Gemini图片分析提示词: {}", prompt);
        
        // 构建请求体（包含文本和图片）
        Map<String, Object> request = new HashMap<>();
        Map<String, Object> content = new HashMap<>();
        
        // 文本部分
        Map<String, Object> textPart = new HashMap<>();
        textPart.put("text", prompt);
        
        // 图片部分
        Map<String, Object> imagePart = new HashMap<>();
        Map<String, Object> inlineData = new HashMap<>();
        inlineData.put("mime_type", "image/jpeg");
        inlineData.put("data", base64Image);
        imagePart.put("inline_data", inlineData);
        
        content.put("parts", new Object[]{textPart, imagePart});
        request.put("contents", new Object[]{content});
        
        // 发送请求
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost httpPost = new HttpPost(url);
            httpPost.setHeader("Content-Type", "application/json");
            
            String jsonRequest = objectMapper.writeValueAsString(request);
            httpPost.setEntity(new StringEntity(jsonRequest, "UTF-8"));
            
            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                HttpEntity entity = response.getEntity();
                String responseBody = EntityUtils.toString(entity);
                
                if (response.getStatusLine().getStatusCode() != 200) {
                    throw new RuntimeException("Gemini API调用失败: " + responseBody);
                }
                
                log.info("Gemini多模态API调用成功");
                log.info("Gemini API原始响应: {}", responseBody);
                return parseGeminiResponse(responseBody);
            }
        }
    }
    
    /**
     * 构建直接图片分析的提示词 - 专注于志愿者平台的救助协作
     */
    private String buildDirectAnalysisPrompt(String userDescription) {
        return String.format("""
            你是一个专业的流浪动物救助顾问，正在协助志愿者平台用户发布救助求助信息。有志愿者发现了一只需要帮助的动物，你需要帮助他们：
            1. 快速评估动物的紧急程度
            2. 指导现场应急处理
            3. 生成有效的志愿者求助信息
            
            发现者描述：%s
            
            请基于图片分析并为志愿者平台提供以下信息：
            
            【紧急度评估】- 帮助志愿者判断优先级
            • 紧急等级：[低优先级/中等紧急/高度紧急/生命危急] 
            • 是否需要立即专业救助：是/否
            • 建议响应时间：多长时间内需要志愿者到达现场
            
            【现场指导】- 给发现者的即时建议
            • 立即要做的3件事（保护动物和自己安全）
            • 绝对不能做的事（避免好心办坏事）
            • 如何安全接近和处理
            
            【志愿者协作信息】- 帮助生成求助帖内容
            • 需要什么类型的志愿者（有经验的救助者/新手志愿者/兽医等）
            • 需要携带的物品和工具
            • 预计需要几个人协助
            • 交通和地点要求
            
            【动物状况专业分析】- 给志愿者的参考信息
            • 动物种类、大概年龄、体型大小
            • 可见的健康问题或受伤情况
            • 行为状态和配合度预判
            • 可能的品种特殊需求
            
            【后续计划建议】- 救助后的安排指导
            • 是否需要紧急就医
            • 临时安置建议（寄养/医院/救助站）
            • 长期安排建议
            
            【自动生成内容】- 直接可用的文案
            • 志愿者招募帖：标题+详细描述+紧急程度标签
            • 兽医咨询信息：专业医疗状况描述
            • 社交媒体扩散文案：吸引更多志愿者关注
            
            请严格按照以下JSON格式返回：
            {
                "emergency_assessment": {
                    "priority_level": "紧急等级",
                    "needs_immediate_help": "是否需要立即救助",
                    "response_time_needed": "建议响应时间",
                    "risk_factors": "主要风险因素"
                },
                "immediate_actions": [
                    "发现者立即要做的第1件事",
                    "发现者立即要做的第2件事", 
                    "发现者立即要做的第3件事"
                ],
                "do_not_actions": [
                    "绝对不能做的事1",
                    "绝对不能做的事2",
                    "绝对不能做的事3"
                ],
                "volunteer_needs": {
                    "required_volunteer_type": "需要的志愿者类型",
                    "required_items": "需要携带的物品",
                    "estimated_people_needed": "预计需要人数",
                    "location_requirements": "地点和交通要求"
                },
                "animal_analysis": {
                    "species_and_breed": "动物种类和品种",
                    "age_and_size": "年龄和体型",
                    "health_condition": "健康状况评估",
                    "behavior_prediction": "行为和配合度预判"
                },
                "follow_up_plan": {
                    "medical_urgency": "医疗紧急程度",
                    "temporary_care": "临时安置建议",
                    "long_term_plan": "长期安排建议"
                },
                "generated_content": {
                    "volunteer_recruitment_post": "志愿者招募帖完整内容",
                    "vet_consultation_info": "兽医咨询专业描述",
                    "social_media_appeal": "社交媒体扩散文案"
                }
            }
            
            重要要求：
            1. 语言通俗易懂，考虑志愿者可能是普通市民
            2. 突出紧急程度，帮助志愿者排优先级
            3. 生成的招募帖要有吸引力，能快速获得帮助
            4. 安全第一，保护志愿者和动物双方安全
            5. 考虑志愿者平台的协作特点，信息要便于传播和理解
            6. 只返回JSON格式，确保能正确解析
            """, userDescription != null ? userDescription : "发现一只需要帮助的流浪动物，寻求志愿者协助");
    }
    
    /**
     * 解析Gemini API响应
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
                    
                    // 输出AI的完整分析结果到日志
                    log.info("=== AI详细分析结果 ===");
                    log.info("完整AI响应内容：\n{}", text);
                    log.info("=== 分析结果结束 ===");
                    
                    // 提取JSON部分
                    int jsonStart = text.indexOf("{");
                    int jsonEnd = text.lastIndexOf("}");
                    if (jsonStart >= 0 && jsonEnd > jsonStart) {
                        String jsonResult = text.substring(jsonStart, jsonEnd + 1);
                        log.info("提取的JSON结果：{}", jsonResult);
                        
                        // 尝试解析JSON验证格式
                        try {
                            JsonNode resultNode = objectMapper.readTree(jsonResult);
                            if (resultNode.has("detailed_analysis")) {
                                log.info("详细分析内容：{}", resultNode.get("detailed_analysis").asText());
                            }
                            if (resultNode.has("tags")) {
                                log.info("识别标签：{}", resultNode.get("tags"));
                            }
                            if (resultNode.has("suggestions")) {
                                log.info("救助建议：{}", resultNode.get("suggestions"));
                            }
                        } catch (Exception e) {
                            log.warn("JSON解析失败，但仍返回原始结果", e);
                        }
                        
                        return jsonResult;
                    }
                    
                    log.warn("未找到JSON格式，返回完整文本：{}", text);
                    return text;
                }
            }
        }
        
        throw new RuntimeException("无法解析Gemini API响应");
    }
}
