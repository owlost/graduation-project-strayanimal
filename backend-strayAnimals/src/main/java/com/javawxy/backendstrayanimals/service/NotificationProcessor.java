package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

@Component
public class NotificationProcessor {
    
    @Autowired
    private NotificationDelayQueue delayQueue;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String USER_NOTIFICATIONS_KEY = "user:notifications:";
    private static final String USER_UNREAD_COUNT_KEY = "user:unread:count:";
    
    /**
     * every 30s check
     */
    @Scheduled(fixedRate = 30000)
    public void processDelayedNotifications() {
        //check expired notification.
        Set<Object> expiredNotifications = delayQueue.getExpiredNotifications();
        for (Object obj : expiredNotifications) {
            if (obj instanceof NotificationData) {
                NotificationData notification = (NotificationData) obj;
                processNotification(notification);
            }
        }
    }
    
    /**
     * deliver notification
     */
    private void processNotification(NotificationData notification) {
        try {
            // for immediate notification
            if (notification.getNotificationId() == null) {
                notification.setNotificationId(java.util.UUID.randomUUID().toString());
            }
            notification.setCreateTime(LocalDateTime.now());
            // store notification to redis
            String userKey = USER_NOTIFICATIONS_KEY + notification.getUserId();
            //leftPush -->newest first
            redisTemplate.opsForList().leftPush(userKey, notification);
            redisTemplate.expire(userKey, Duration.ofDays(30)); // expire time
            // unread number
            incrementUnreadCount(notification.getUserId());
        } catch (Exception e) {
            System.err.println("Error processing notification: " + e.getMessage());
        }
    }
    
    /**
     * increase user unread notification count
     */
    private void incrementUnreadCount(String userId) {
        String countKey = USER_UNREAD_COUNT_KEY + userId;
        redisTemplate.opsForValue().increment(countKey);
        redisTemplate.expire(countKey, Duration.ofDays(30));
    }

    /**
     * immediately notify
     * @param notification
     */
    public void processImmediateNotification(NotificationData notification) {
        processNotification(notification);
    }
}
