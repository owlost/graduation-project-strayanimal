package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Activity Check-in Entity
 * Records volunteer check-ins for group activities.
 */
@Data
@TableName("activity_check_in")
public class ActivityCheckIn {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer userId;

    private Integer activityId;

    private LocalDateTime checkInTime;

    private String checkInType;

    private String note;
}