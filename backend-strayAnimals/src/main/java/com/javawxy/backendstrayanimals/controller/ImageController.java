package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.Image;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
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
           File dir = new File(savePath);
            if (!dir.exists()) dir.mkdirs();
            // Get file extension
            String originalFilename = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            //get unique file name to avoid other name problem
            String fileName = UUID.randomUUID() + fileExtension;
            // Save to directory
            file.transferTo(new File(savePath + fileName));
            String url = "/upload/" + fileName;
            Image image = new Image();
            image.setImageUrl(url);
            image.setUploadTime(LocalDateTime.now());
            imageMapper.insert(image);
            // Return id and url
            Map<String, Object> data = new HashMap<>();
            data.put("id", image.getId());
            data.put("imageUrl", image.getImageUrl());
            return Result.ok(data);
        } catch (Exception e) {
            return Result.fail("Image upload failed: " + e.getMessage());
        }
    }
}