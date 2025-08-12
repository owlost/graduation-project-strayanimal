package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.Result;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI分析服务接口
 */
public interface IAIAnalysisService {
    
    /**
     * 分析动物图片
     * @param file 图片文件
     * @return 分析结果
     */
    Result analyzeAnimalImage(MultipartFile file);
    
    /**
     * 获取分析历史记录
     * @return 历史记录列表
     */
    Result getAnalysisHistory();
}
