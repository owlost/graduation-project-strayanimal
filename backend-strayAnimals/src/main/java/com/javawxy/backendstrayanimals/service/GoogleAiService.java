package com.javawxy.backendstrayanimals.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;


/**
 * sent request to google ai
 */
@Slf4j
@Service
public class GoogleAiService {

    @Value("${google.api.key}")
    private String apiKey;

    /**
     * AI analyze animal image - using official SDK
     */
    public String analyzeRescueImage(byte[] imageBytes, String userDescription) {
        try {
            Client client = Client.builder().apiKey("AIzaSyCKY88iuK5OTBODJ87GUAcnMcR2urMJxiE").build();
            // build text and image content
            Content content = Content.fromParts(
                    Part.fromText(buildDirectAnalysisPrompt(userDescription)),
                    Part.fromBytes(imageBytes, "image/jpeg")
            );
            GenerateContentResponse response = client.models.generateContent(
                    "gemini-2.0-flash",
                    content,
                    null
            );

            // Use official recommended text() to extract text (Prompt constrains return as JSON)
            String aiResultJsonString = response.text();
            if (aiResultJsonString == null) {
                throw new RuntimeException("AI returned empty response text");
            }
            System.out.println("This is AI raw response!!!!!!!!!!!!!!!!" + aiResultJsonString);
            return aiResultJsonString;

        } catch (Exception e) {
            throw new RuntimeException("AI analysis failed: " + e.getMessage());
        }
    }

    /**
     * gemini help to improve the prompt
     * 2025-8-12
     * prompt
     */
    private String buildDirectAnalysisPrompt(String userDescription) {
        return String.format("""
            You are an animal identification and field-triage expert. Analyze this image and give guidance for rescue volunteers.
            User description: %s
            
            IMPORTANT: First determine if there is actually an animal in the image. If NO animal is detected, return:
            {
                "animal_type": "Non-animal",
                "health_status": "Not applicable",
                "urgency_level": "Not applicable",
                "immediate_actions": ["This image does not contain an animal"]
            }
            
            If an animal IS detected, provide ONLY these fields:
            1) animal_type: species and breed if recognizable
            2) health_status: concise but clear health/state assessment
            3) urgency_level: one of [Lost Pet, Moderate Emergency, High Emergency, Life Critical]
            4) immediate_actions: 3-5 specific, condition-based steps tailored to what you see
            
            Immediate actions must be practical and targeted. Prefer concrete actions over generic advice. 
            Each action line should be imperative mood, no filler.
            Return PURE JSON ONLY (no explanations, no Markdown, no backticks).
            
            JSON format for animals:
            {
                "animal_type": "Dog - Breed or mix" ,
                "health_status": "State summary (e.g., 'Possible injury to hind leg')",
                "urgency_level": "Lost Pet | Moderate Emergency | High Emergency | Life Critical",
                "immediate_actions": [ "Action 1", "Action 2", "Action 3", "Action 4 (optional)", "Action 5 (optional)"
                ]
            }
            """, userDescription != null ? userDescription : "Found a stray animal that needs help");
    }
}