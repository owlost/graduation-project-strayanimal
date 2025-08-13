package com.javawxy.backendstrayanimals.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Solo Rescue Entity
 * Stores user-posted requests for single-volunteer rescues.
 */
@Data
@TableName("solo_rescue")
public class SoloRescue {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer posterId;

    private String title;

    private String description;

    private String locationText;

    private Double longitude;

    private Double latitude;

    private String contactInfo;

    private String status;

    private Integer assignedVolunteerId;

    private LocalDateTime postTime;

    private LocalDateTime claimTime;

    private LocalDateTime completeTime;

    private String aiAnalysisResult;

    private String emergencyLevel;

    private String animalSpecies;
}
