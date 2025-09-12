package com.javawxy.backendstrayanimals.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;


@RestController
@RequestMapping("/notifications")
public class NotificationController {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String USER_NOTIFICATIONS_KEY = "user:notifications:";
    private static final String USER_UNREAD_COUNT_KEY = "user:unread:count:";
    
    /**
     *  notification list
     */
    @GetMapping("/list")
    public Result getNotifications() {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            // From redis, range(key, start, end)
            List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, - 1);
            List<NotificationData> result = null;
            if (notifications != null) {
                result = notifications.stream()
                    .map(obj -> (NotificationData) obj) // Type cast
                    .toList();
            } else {
                result = new java.util.ArrayList<>();
            }
            return Result.ok(result);
        } catch (Exception e) {
            return Result.fail("Error getting notification list");
        }
    }
    
    /**
     *  unread number
     */
    @GetMapping("/unread-count")
    public Result getUnreadCount() {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            Object count = redisTemplate.opsForValue().get(countKey);
            Long unreadCount = count != null ? Long.valueOf(count.toString()) : 0L;
            return Result.ok(unreadCount);
        } catch (Exception e) {
            return Result.fail("Failed to get unread number");
        }
    }
    
    /**
     * Mark notifications as read
     */
    @PostMapping("/mark-read")
    public Result markAsRead(@RequestParam(required = false) String notificationId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            
            if (notificationId != null && !notificationId.isEmpty()) {
                // Mark specific notification as read
                List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);
                
                if (notifications != null) {
                    for (int i = 0; i < notifications.size(); i++) {
                        if (notifications.get(i) instanceof NotificationData) {
                            NotificationData notification = (NotificationData) notifications.get(i);
                            if (notificationId.equals(notification.getNotificationId()) && !notification.getIsRead()) {
                                notification.setIsRead(true);
                                // Update data in Redis
                                redisTemplate.opsForList().set(userKey, i, notification);
                                // Decrease unread count
                                redisTemplate.opsForValue().decrement(countKey);
                                break;
                            }
                        }
                    }
                }
            } else {
                // Mark all notifications as read
                List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);
                
                if (notifications != null) {
                    for (int i = 0; i < notifications.size(); i++) {
                        if (notifications.get(i) instanceof NotificationData) {
                            NotificationData notification = (NotificationData) notifications.get(i);
                            notification.setIsRead(true);
                            redisTemplate.opsForList().set(userKey, i, notification);
                        }
                    }
                }
                // Clear unread count
                redisTemplate.delete(countKey);
            }
            return Result.ok("Marked successfully");
        } catch (Exception e) {
            return Result.fail("Failed to mark");
        }
    }

    @DeleteMapping("/delete")
    public Result deleteNotification(@RequestParam String notificationId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            // Get list to find the complete object we want to delete
            List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);

            if (notifications == null || notifications.isEmpty()) {
                return Result.fail("list is null");
            }
            NotificationData notificationToDelete = null;
            for (Object obj : notifications) {
                // Check if obj is NotificationData type
                if (obj instanceof NotificationData) {
                    NotificationData notification = (NotificationData) obj; // Force cast
                    if (notificationId.equals(notification.getNotificationId())) {
                        notificationToDelete = notification;
                        break;
                    }
                }
            }
            // If found
            if (notificationToDelete != null) {
                // Use LREM command to delete directly in Redis, efficient
                redisTemplate.opsForList().remove(userKey, 1, notificationToDelete);
                // Update count if delete unread item
                if (!notificationToDelete.getIsRead()) {
                    redisTemplate.opsForValue().decrement(countKey);
                }
                return Result.ok("Delete successfully");
            } else {
                return Result.fail("Failed to delete");
            }
        } catch (Exception e) {
            return Result.fail("Failed to delete: " + e.getMessage());
        }
    }
    

    @DeleteMapping("/clear")
    public Result clearAllNotifications() {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            redisTemplate.delete(userKey);
            redisTemplate.delete(countKey);
            return Result.ok("Cleared successfully");
        } catch (Exception e) {
            return Result.fail("Failed to clear");
        }
    }
}
