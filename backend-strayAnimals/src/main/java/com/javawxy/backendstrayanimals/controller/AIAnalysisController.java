package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IAIAnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI动物分析控制器
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AIAnalysisController {
    
    @Autowired
    private IAIAnalysisService aiAnalysisService;
    
    /**
     * 分析动物图片
     * @param file 上传的图片文件
     * @return AI分析结果
     */
    @PostMapping("/analyze-animal")
    public Result analyzeAnimal(@RequestParam("file") MultipartFile file) {
        log.info("收到AI动物分析请求，文件名：{}, 大小：{} bytes", 
                file.getOriginalFilename(), file.getSize());
        
        if (file.isEmpty()) {
            return Result.fail("请上传图片文件");
        }
        
        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.fail("只支持图片文件上传");
        }
        
        try {
            return aiAnalysisService.analyzeAnimalImage(file);
        } catch (Exception e) {
            log.error("AI分析失败", e);
            return Result.fail("AI分析失败，请稍后重试");
        }
    }
    
    /**
     * 获取AI分析历史记录
     * @return 分析历史列表
     */
    @GetMapping("/analysis-history")
    public Result getAnalysisHistory() {
        try {
            return aiAnalysisService.getAnalysisHistory();
        } catch (Exception e) {
            log.error("获取分析历史失败", e);
            return Result.fail("获取历史记录失败");
        }
    }
}
