package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Image Entity
 * Central table for storing information about all uploaded images.
 */
@Data
@TableName("image")
public class Image {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String imageUrl;

    private LocalDateTime uploadTime;

    private Integer uploaderId;
}
