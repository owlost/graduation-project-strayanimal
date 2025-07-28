package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Group Activity Entity
 * Stores info about planned events requiring multiple volunteers.
 */
@Data
@TableName("group_activity")
public class GroupActivity {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer activityTypeId;

    private String title;

    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String locationText;

    private Double longitude;

    private Double latitude;

    private Integer totalSlots;

    private Integer availableSlots;

    private String status;

    private Integer creatorId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer volunteerHoursCredit;

    @TableField(exist = false)
    private Double distance;
}
