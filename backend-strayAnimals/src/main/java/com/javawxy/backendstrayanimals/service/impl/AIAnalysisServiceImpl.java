package com.javawxy.backendstrayanimals.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.GoogleAiService;
import com.javawxy.backendstrayanimals.service.IAIAnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * AI分析服务实现类 - 使用Google AI API
 */
@Slf4j
@Service
public class AIAnalysisServiceImpl implements IAIAnalysisService {

    @Autowired
    private GoogleAiService googleAiService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Result analyzeAnimalImage(MultipartFile file) {
        try {
            log.info("开始分析图片：{}", file.getOriginalFilename());

            // 获取图片的字节数据
            byte[] imageBytes = file.getBytes();

            // 构建用户描述（可以从文件名或其他地方获取，这里暂时使用默认描述）
            String userDescription = "请分析这张图片中的动物，识别其种类、状态和环境，并提供救助建议。";

            try {
                // 调用Google AI服务进行分析
                String aiResultJsonString = googleAiService.analyzeRescueImage(imageBytes, userDescription);

                // 解析AI返回的JSON字符串
                JsonNode rootNode = objectMapper.readTree(aiResultJsonString);

                // 构建返回结果 - 适配志愿者平台结构
                Map<String, Object> analysisResult = new HashMap<>();

                // 紧急度评估
                Map<String, Object> emergencyAssessment = new HashMap<>();
                if (rootNode.has("emergency_assessment")) {
                    JsonNode emergencyNode = rootNode.get("emergency_assessment");
                    emergencyAssessment.put("priority_level", emergencyNode.get("priority_level").asText("中等紧急"));
                    emergencyAssessment.put("needs_immediate_help", emergencyNode.get("needs_immediate_help").asText("否"));
                    emergencyAssessment.put("response_time_needed", emergencyNode.get("response_time_needed").asText("24小时内"));
                    emergencyAssessment.put("risk_factors", emergencyNode.get("risk_factors").asText(""));
                    log.info("紧急度评估: {}", emergencyAssessment);
                }

                // 立即行动指导
                List<String> immediateActions = new ArrayList<>();
                if (rootNode.has("immediate_actions") && rootNode.get("immediate_actions").isArray()) {
                    for (JsonNode actionNode : rootNode.get("immediate_actions")) {
                        immediateActions.add(actionNode.asText());
                    }
                    log.info("立即行动指导: {}", immediateActions);
                }

                // 禁止事项
                List<String> doNotActions = new ArrayList<>();
                if (rootNode.has("do_not_actions") && rootNode.get("do_not_actions").isArray()) {
                    for (JsonNode actionNode : rootNode.get("do_not_actions")) {
                        doNotActions.add(actionNode.asText());
                    }
                    log.info("禁止事项: {}", doNotActions);
                }

                // 志愿者需求
                Map<String, String> volunteerNeeds = new HashMap<>();
                if (rootNode.has("volunteer_needs")) {
                    JsonNode volunteerNode = rootNode.get("volunteer_needs");
                    volunteerNeeds.put("required_volunteer_type", volunteerNode.get("required_volunteer_type").asText(""));
                    volunteerNeeds.put("required_items", volunteerNode.get("required_items").asText(""));
                    volunteerNeeds.put("estimated_people_needed", volunteerNode.get("estimated_people_needed").asText(""));
                    volunteerNeeds.put("location_requirements", volunteerNode.get("location_requirements").asText(""));
                    log.info("志愿者需求: {}", volunteerNeeds);
                }

                // 动物分析
                Map<String, String> animalAnalysis = new HashMap<>();
                if (rootNode.has("animal_analysis")) {
                    JsonNode animalNode = rootNode.get("animal_analysis");
                    animalAnalysis.put("species_and_breed", animalNode.get("species_and_breed").asText(""));
                    animalAnalysis.put("age_and_size", animalNode.get("age_and_size").asText(""));
                    animalAnalysis.put("health_condition", animalNode.get("health_condition").asText(""));
                    animalAnalysis.put("behavior_prediction", animalNode.get("behavior_prediction").asText(""));
                    log.info("动物分析: {}", animalAnalysis);
                }

                // 后续计划
                Map<String, String> followUpPlan = new HashMap<>();
                if (rootNode.has("follow_up_plan")) {
                    JsonNode planNode = rootNode.get("follow_up_plan");
                    followUpPlan.put("medical_urgency", planNode.get("medical_urgency").asText(""));
                    followUpPlan.put("temporary_care", planNode.get("temporary_care").asText(""));
                    followUpPlan.put("long_term_plan", planNode.get("long_term_plan").asText(""));
                    log.info("后续计划: {}", followUpPlan);
                }

                // 自动生成内容
                Map<String, String> generatedContent = new HashMap<>();
                if (rootNode.has("generated_content")) {
                    JsonNode contentNode = rootNode.get("generated_content");
                    generatedContent.put("volunteer_recruitment_post", contentNode.get("volunteer_recruitment_post").asText(""));
                    generatedContent.put("vet_consultation_info", contentNode.get("vet_consultation_info").asText(""));
                    generatedContent.put("social_media_appeal", contentNode.get("social_media_appeal").asText(""));
                    log.info("自动生成内容: {}", generatedContent);
                }

                // 为了向后兼容，创建传统格式的标签和详细信息
                List<Map<String, Object>> tags = createTagsFromVolunteerAnalysis(emergencyAssessment, animalAnalysis);
                Map<String, String> details = createDetailsFromVolunteerAnalysis(animalAnalysis, emergencyAssessment);

                // 组装最终结果
                analysisResult.put("emergency_assessment", emergencyAssessment);
                analysisResult.put("immediate_actions", immediateActions);
                analysisResult.put("do_not_actions", doNotActions);
                analysisResult.put("volunteer_needs", volunteerNeeds);
                analysisResult.put("animal_analysis", animalAnalysis);
                analysisResult.put("follow_up_plan", followUpPlan);
                analysisResult.put("generated_content", generatedContent);

                // 保留原有字段用于兼容性
                analysisResult.put("tags", tags);
                analysisResult.put("details", details);
                analysisResult.put("suggestions", immediateActions); // 建议映射为立即行动
                analysisResult.put("analysisTime", System.currentTimeMillis());

                log.info("Google AI分析完成");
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
     * 从志愿者分析创建标签
     */
    private List<Map<String, Object>> createTagsFromVolunteerAnalysis(Map<String, Object> emergencyAssessment, Map<String, String> animalAnalysis) {
        List<Map<String, Object>> tags = new ArrayList<>();
        
        // 根据紧急程度创建标签
        String priorityLevel = (String) emergencyAssessment.get("priority_level");
        if (priorityLevel != null) {
            tags.add(createTag("紧急程度:" + priorityLevel, 0.95f));
        }
        
        // 根据动物分析创建标签
        String species = animalAnalysis.get("species_and_breed");
        if (species != null && !species.isEmpty()) {
            tags.add(createTag("动物:" + species, 0.90f));
        }
        
        String healthCondition = animalAnalysis.get("health_condition");
        if (healthCondition != null && !healthCondition.isEmpty()) {
            tags.add(createTag("健康状况", 0.85f));
        }
        
        // 是否需要立即帮助的标签
        String needsHelp = (String) emergencyAssessment.get("needs_immediate_help");
        if ("是".equals(needsHelp)) {
            tags.add(createTag("紧急求助", 0.98f));
        } else {
            tags.add(createTag("志愿者协助", 0.80f));
        }
        
        return tags;
    }
    
    /**
     * 从志愿者分析创建详细信息
     */
    private Map<String, String> createDetailsFromVolunteerAnalysis(Map<String, String> animalAnalysis, Map<String, Object> emergencyAssessment) {
        Map<String, String> details = new HashMap<>();
        
        // 从动物分析提取信息
        details.put("species", animalAnalysis.get("species_and_breed"));
        details.put("age_size", animalAnalysis.get("age_and_size"));
        details.put("health", animalAnalysis.get("health_condition"));
        details.put("behavior", animalAnalysis.get("behavior_prediction"));
        
        // 从紧急评估提取信息
        details.put("priority", (String) emergencyAssessment.get("priority_level"));
        details.put("response_time", (String) emergencyAssessment.get("response_time_needed"));
        details.put("urgent_help", (String) emergencyAssessment.get("needs_immediate_help"));
        details.put("risk_factors", (String) emergencyAssessment.get("risk_factors"));
        
        return details;
    }
    
    private Map<String, Object> createTag(String label, float confidence) {
        Map<String, Object> tag = new HashMap<>();
        tag.put("label", label);
        tag.put("confidence", confidence);
        return tag;
    }
    
    @Override
    public Result getAnalysisHistory() {
        return Result.ok(new ArrayList<>());
    }
}