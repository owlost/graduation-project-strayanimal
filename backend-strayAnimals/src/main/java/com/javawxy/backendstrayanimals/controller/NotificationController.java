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

/**
 * 通知控制器
 */
@RestController
@RequestMapping("/notifications")
public class NotificationController {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String USER_NOTIFICATIONS_KEY = "user:notifications:";
    private static final String USER_UNREAD_COUNT_KEY = "user:unread:count:";
    
    /**
     * get notification list
     */
    @GetMapping("/list")
    public Result getNotifications() {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            //from redis, range(key, start, end)
            List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, - 1);
            List<NotificationData> result = null;
            if (notifications != null) {
                result = notifications.stream()
                    .map(obj -> (NotificationData) obj) //type cast
                    .toList();
            } else {
                result = new java.util.ArrayList<>();
            }
            return Result.ok(result);
        } catch (Exception e) {
            return Result.fail("error get notification list");
        }
    }
    
    /**
     * get unread number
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
            return Result.fail("fail to get unread number.");
        }
    }
    
    /**
     * 标记通知为已读
     */
    @PostMapping("/mark-read")
    public Result markAsRead(@RequestParam(required = false) String notificationId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            
            if (notificationId != null && !notificationId.isEmpty()) {
                // 标记特定通知为已读
                List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);
                
                if (notifications != null) {
                    for (int i = 0; i < notifications.size(); i++) {
                        if (notifications.get(i) instanceof NotificationData) {
                            NotificationData notification = (NotificationData) notifications.get(i);
                            if (notificationId.equals(notification.getNotificationId()) && !notification.getIsRead()) {
                                notification.setIsRead(true);
                                // 更新Redis中的数据
                                redisTemplate.opsForList().set(userKey, i, notification);
                                // 减少未读计数
                                redisTemplate.opsForValue().decrement(countKey);
                                break;
                            }
                        }
                    }
                }
            } else {
                // 标记所有通知为已读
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
                // 清空未读计数
                redisTemplate.delete(countKey);
            }
            return Result.ok("标记成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("标记失败");
        }
    }

    @DeleteMapping("/delete")
    public Result deleteNotification(@RequestParam String notificationId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            // 步骤 1: 仍然需要获取列表来找到我们要删除的那个完整的对象
            List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);

            if (notifications == null || notifications.isEmpty()) {
                return Result.fail("list is null");
            }
            NotificationData notificationToDelete = null;
            for (Object obj : notifications) {
                //whether obj is in NotificationData type.
                if (obj instanceof NotificationData) {
                    NotificationData notification = (NotificationData) obj; // force cast
                    if (notificationId.equals(notification.getNotificationId())) {
                        notificationToDelete = notification;
                        break;
                    }
                }
            }
            // if found
            if (notificationToDelete != null) {
                // 步骤 2: 使用 LREM 命令直接在 Redis 中删除，这非常高效
                redisTemplate.opsForList().remove(userKey, 1, notificationToDelete);
                // update count if delete unRead item.
                if (!notificationToDelete.getIsRead()) {
                    redisTemplate.opsForValue().decrement(countKey);
                }
                return Result.ok("Delete successfully");
            } else {
                return Result.fail("fail to delete");
            }
        } catch (Exception e) {
            return Result.fail("Fail to delete " + e.getMessage());
        }
    }
    
    /**
     * 清空所有通知
     */
    @DeleteMapping("/clear")
    public Result clearAllNotifications() {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            redisTemplate.delete(userKey);
            redisTemplate.delete(countKey);
            return Result.ok("success clear");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("fail clear");
        }
    }
}
