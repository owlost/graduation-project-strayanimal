package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("group_activity_image")
public class GroupActivityImage {

    private Integer activityId;

    private Integer imageId;
}
