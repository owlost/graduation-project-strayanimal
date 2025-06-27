package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * Group Activity Image Entity
 * Links group activities to their images.
 * Note: This table has a composite primary key in the DB.
 * For MyBatis-Plus, we often omit @TableId here unless using a specific composite key strategy.
 */
@Data
@TableName("group_activity_image")
public class GroupActivityImage {

    private Integer activityId;

    private Integer imageId;
}
