package com.javawxy.backendstrayanimals.pojo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GroupActivityVO {
    private Integer id;
    private String title;
    private String description;
    private String activityTypeName;
    private Integer activityTypeId;
    private String locationText;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer totalSlots;
    private Integer availableSlots;
    private String status;
    private Integer volunteerHoursCredit;
    private Double longitude;
    private Double latitude;
    private List<String> imageUrls; // 图片URL列表
    private List<Integer> imageIds; // 新增/编辑时用
    private Double distance;
}