package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IAIAnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * ai analysis controller
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AIAnalysisController {
    
    @Autowired
    private IAIAnalysisService aiAnalysisService;
    
    /**
     * ai analysis animal image
     * @param file uploaded image file
     * @return ai analysis result
     */
    @PostMapping("/analyze-animal")
    public Result analyzeAnimal(@RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return Result.fail("please upload image file");
        }
        
        // file type
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.fail("plz uplode image.");
        }
        
        try {
            return aiAnalysisService.analyzeAnimalImage(file);
        } catch (Exception e) {
            return Result.fail("AI analysis fail");
        }
    }

}
