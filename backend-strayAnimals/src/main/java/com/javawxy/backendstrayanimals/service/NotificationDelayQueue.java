package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Redis延时队列组件
 * 用于处理延时通知任务
 */
@Component
public class NotificationDelayQueue {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String DELAY_QUEUE_KEY = "notification:delay:queue";
    
    /**
     * 添加延时通知任务
     * @param notificationData 通知数据
     * @param delaySeconds 延时秒数
     */
    public void addDelayedNotification(NotificationData notificationData, long delaySeconds) {
        // 为通知生成唯一ID
        if (notificationData.getNotificationId() == null) {
            notificationData.setNotificationId(UUID.randomUUID().toString());
        }
        
        long executeTime = System.currentTimeMillis() + delaySeconds * 1000;
        
        // 使用ZSet存储延时任务，score为执行时间
        redisTemplate.opsForZSet().add(
            DELAY_QUEUE_KEY, 
            notificationData, 
            executeTime
        );
        
        System.out.println("Added delayed notification: " + notificationData.getTitle() + 
                          " for user: " + notificationData.getUserId() + 
                          " delay: " + delaySeconds + " seconds");
    }
    
    /**
     * 获取到期的通知任务
     */
    public Set<Object> getExpiredNotifications() {
        long currentTime = System.currentTimeMillis();
        
        // 获取所有到期的任务
        Set<Object> expiredTasks = redisTemplate.opsForZSet()
            .rangeByScore(DELAY_QUEUE_KEY, 0, currentTime);
            
        if (expiredTasks != null && !expiredTasks.isEmpty()) {
            // 删除已处理的任务
            redisTemplate.opsForZSet()
                .removeRangeByScore(DELAY_QUEUE_KEY, 0, currentTime);
        }
        
        return expiredTasks != null ? expiredTasks : new java.util.HashSet<>();
    }
    
    /**
     * 取消指定的延时通知
     * @param notificationData 要取消的通知
     */
    public void cancelDelayedNotification(NotificationData notificationData) {
        redisTemplate.opsForZSet().remove(DELAY_QUEUE_KEY, notificationData);
    }
    
    /**
     * 获取队列中任务数量
     */
    public Long getQueueSize() {
        return redisTemplate.opsForZSet().count(DELAY_QUEUE_KEY, 0, Double.MAX_VALUE);
    }
}
