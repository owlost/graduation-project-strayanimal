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
    
    /**
     * 用户ID
     */
    private String userId;
    
    /**
     * 活动ID
     */
    private String activityId;
    
    /**
     * 通知类型
     */
    private String type;
    
    /**
     * 通知标题
     */
    private String title;
    
    /**
     * 通知内容
     */
    private String content;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 是否已读
     */
    private Boolean isRead = false;
    
    /**
     * 扩展数据
     */
    private Map<String, Object> extraData;
    
    /**
     * 通知ID（用于标识唯一通知）
     */
    private String notificationId;
}
