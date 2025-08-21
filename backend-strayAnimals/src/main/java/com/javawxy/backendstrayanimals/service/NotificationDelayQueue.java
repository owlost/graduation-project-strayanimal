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

    public void addDelayedNotification(NotificationData notificationData, long delaySeconds) {
        // unique id
        if (notificationData.getNotificationId() == null) {
            notificationData.setNotificationId(UUID.randomUUID().toString());
        }
        long executeTime = System.currentTimeMillis() + delaySeconds * 1000;//millisecond
        // use ZSet store delay task(key, member,score(time))
        //zset can sorted by execute time.
        redisTemplate.opsForZSet().add(DELAY_QUEUE_KEY, notificationData, executeTime);
    }

    /**
     * 获取到期! 到期就要处理了!!
     * @return set because unique, and do not need sequence
     */
    public Set<Object> getExpiredNotifications() {
        long currentTime = System.currentTimeMillis();
        // 获取所有到期的任务
        //score 在 0 ~ 当前时间 的元素说明到期
        Set<Object> expiredTasks = redisTemplate.opsForZSet()
            .rangeByScore(DELAY_QUEUE_KEY, 0, currentTime);
        if (expiredTasks != null && !expiredTasks.isEmpty()) {
            // 从delay queue中移除哇
            redisTemplate.opsForZSet()
                .removeRangeByScore(DELAY_QUEUE_KEY, 0, currentTime);
        }
        return expiredTasks != null ? expiredTasks : new java.util.HashSet<>();
    }
}
