package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * 通知处理器
 * 定时处理延时队列中的通知任务
 */
@Component
public class NotificationProcessor {
    
    @Autowired
    private NotificationDelayQueue delayQueue;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String USER_NOTIFICATIONS_KEY = "user:notifications:";
    private static final String USER_UNREAD_COUNT_KEY = "user:unread:count:";
    
    /**
     * 每30秒检查一次延时队列
     */
    @Scheduled(fixedRate = 30000)
    public void processDelayedNotifications() {
        Set<Object> expiredNotifications = delayQueue.getExpiredNotifications();
        
        if (!expiredNotifications.isEmpty()) {
            System.out.println("Processing " + expiredNotifications.size() + " expired notifications");
        }
        
        for (Object obj : expiredNotifications) {
            if (obj instanceof NotificationData) {
                NotificationData notification = (NotificationData) obj;
                processNotification(notification);
            }
        }
    }
    
    /**
     * 处理单个通知
     */
    private void processNotification(NotificationData notification) {
        try {
            // 确保通知有唯一ID
            if (notification.getNotificationId() == null) {
                notification.setNotificationId(java.util.UUID.randomUUID().toString());
            }
            
            // 设置处理时间
            notification.setCreateTime(LocalDateTime.now());
            
            // 将通知存储到用户的通知列表中
            String userKey = USER_NOTIFICATIONS_KEY + notification.getUserId();
            
            // 添加到用户通知列表（List结构，最新的在前面）
            redisTemplate.opsForList().leftPush(userKey, notification);
            
            // 设置过期时间（30天）
            redisTemplate.expire(userKey, Duration.ofDays(30));
            
            // 更新未读计数
            incrementUnreadCount(notification.getUserId());
            
            System.out.println("Processed notification: " + notification.getTitle() + 
                              " ID: " + notification.getNotificationId() +
                              " for user: " + notification.getUserId());
            
        } catch (Exception e) {
            System.err.println("Error processing notification: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 增加用户未读通知计数
     */
    private void incrementUnreadCount(String userId) {
        String countKey = USER_UNREAD_COUNT_KEY + userId;
        redisTemplate.opsForValue().increment(countKey);
        redisTemplate.expire(countKey, Duration.ofDays(30));
    }
    
    /**
     * 手动处理通知（用于立即发送）
     */
    public void processImmediateNotification(NotificationData notification) {
        processNotification(notification);
    }
}
