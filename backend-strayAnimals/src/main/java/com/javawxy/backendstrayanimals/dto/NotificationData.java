package com.javawxy.backendstrayanimals.dto;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 通知数据传输对象
 */
@Data
public class NotificationData implements Serializable {
    private String userId;
    
    private String activityId;
    
    private String type;
    
    private String title;
    
    private String content;
    
    private LocalDateTime createTime;
    
    private Boolean isRead = false;
    
    private Map<String, Object> extraData;
    
    private String notificationId;
}
