package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.Image;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/image")
public class ImageController {
    @Autowired
    private ImageMapper imageMapper;

    @Value("${upload.path}")
    private String savePath;

    @PostMapping("/upload")
    public Result upload(@RequestParam("file") MultipartFile file) {
        try {
            java.io.File dir = new java.io.File(savePath);
            if (!dir.exists()) dir.mkdirs();
            
            // 获取文件扩展名
            String originalFilename = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            // 生成安全的文件名：只使用UUID和扩展名，避免中文和特殊字符问题
            String fileName = UUID.randomUUID() + fileExtension;
            file.transferTo(new java.io.File(savePath + fileName));
            String url = "/upload/" + fileName;
            
            log.info("File uploaded successfully: original={}, saved={}, url={}", 
                    originalFilename, fileName, url);

            Image image = new Image();
            image.setImageUrl(url);
            image.setUploadTime(LocalDateTime.now());
            imageMapper.insert(image);

            // 只返回id和imageUrl，避免前端解析出错
            Map<String, Object> data = new HashMap<>();
            data.put("id", image.getId());
            data.put("imageUrl", image.getImageUrl());
            return Result.ok(data);
        } catch (Exception e) {
            log.error("Image upload failed: {}", e.getMessage(), e);
            return Result.fail("Image upload failed: " + e.getMessage());
        }
    }
}