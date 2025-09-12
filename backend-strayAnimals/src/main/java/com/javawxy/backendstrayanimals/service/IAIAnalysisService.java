package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.Result;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI analysis service interface
 */
public interface IAIAnalysisService {
    
    /**
     * Analyze animal image
     * @param file image file
     * @return analysis result
     */
    Result analyzeAnimalImage(MultipartFile file);

}
