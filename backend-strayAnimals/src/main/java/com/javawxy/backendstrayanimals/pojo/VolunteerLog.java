package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("volunteer_log")
public class VolunteerLog {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer userId;

    private LocalDate logDate;

    private Double awardedHours;


    private String activityDescription;

    private String sourceType;

    private Integer sourceId;

    private LocalDateTime createTime;
}
