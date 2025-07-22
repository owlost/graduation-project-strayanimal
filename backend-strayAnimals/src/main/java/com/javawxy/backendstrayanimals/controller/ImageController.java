package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.Image;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            file.transferTo(new java.io.File(savePath + fileName));
            String url = "/upload/" + fileName;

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
            return Result.fail("图片上传失败: " + e.getMessage());
        }
    }
}