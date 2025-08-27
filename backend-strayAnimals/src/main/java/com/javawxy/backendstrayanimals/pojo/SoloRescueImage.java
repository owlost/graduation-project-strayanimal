package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("solo_rescue_image")
public class SoloRescueImage {

    private Integer rescueId;

    private Integer imageId;
}
