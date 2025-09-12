package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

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
     * get expired! need to process!!
     * @return set because unique, and do not need sequence
     */
    public Set<Object> getExpiredNotifications() {
        long currentTime = System.currentTimeMillis();
        // get all expired tasks
        //score in 0 ~ current time means expired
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
