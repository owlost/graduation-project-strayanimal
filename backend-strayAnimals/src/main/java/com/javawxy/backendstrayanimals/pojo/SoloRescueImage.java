package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Solo Rescue Image Entity
 * Links solo rescue posts to their images.
 */
@Data
@TableName("solo_rescue_image")
public class SoloRescueImage {

    private Integer rescueId;

    private Integer imageId;
}
