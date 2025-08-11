package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 通知控制器
 */
@RestController
@RequestMapping("/notifications")  // 移除 /api 前缀，因为Vite代理会移除它
public class NotificationController {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    private static final String USER_NOTIFICATIONS_KEY = "user:notifications:";
    private static final String USER_UNREAD_COUNT_KEY = "user:unread:count:";
    
    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public Result healthCheck() {
        return Result.ok("通知服务正常运行");
    }
    
    /**
     * 获取用户通知列表
     */
    @GetMapping("/list")
    public Result getNotifications(
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(defaultValue = "20") int limit) {
        
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            
            // 获取用户通知列表
            List<Object> notifications = redisTemplate.opsForList()
                .range(userKey, offset, offset + limit - 1);
                
            List<NotificationData> result = null;
            if (notifications != null) {
                result = notifications.stream()
                    .map(obj -> (NotificationData) obj)
                    .collect(Collectors.toList());
            } else {
                result = new java.util.ArrayList<>();
            }
                
            return Result.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("获取通知列表失败");
        }
    }
    
    /**
     * 获取未读通知数量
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
            e.printStackTrace();
            return Result.fail("获取未读数量失败");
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
    
    /**
     * 删除通知
     */
    @DeleteMapping("/delete")
    public Result deleteNotification(@RequestParam String notificationId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            String userKey = USER_NOTIFICATIONS_KEY + currentUser.getId();
            String countKey = USER_UNREAD_COUNT_KEY + currentUser.getId();
            
            List<Object> notifications = redisTemplate.opsForList().range(userKey, 0, -1);
            
            if (notifications != null && !notifications.isEmpty()) {
                NotificationData deletedNotification = null;
                
                // 找到要删除的通知
                for (Object obj : notifications) {
                    if (obj instanceof NotificationData) {
                        NotificationData notification = (NotificationData) obj;
                        if (notificationId.equals(notification.getNotificationId())) {
                            deletedNotification = notification;
                            break;
                        }
                    }
                }
                
                if (deletedNotification != null) {
                    // 过滤掉要删除的通知
                    List<NotificationData> updatedNotifications = notifications.stream()
                        .map(obj -> (NotificationData) obj)
                        .filter(notification -> !notificationId.equals(notification.getNotificationId()))
                        .collect(Collectors.toList());
                    
                    // 删除原来的列表
                    redisTemplate.delete(userKey);
                    
                    // 重新添加过滤后的通知（保持原有顺序，最新的在前面）
                    if (!updatedNotifications.isEmpty()) {
                        // 由于原始顺序是最新在前，我们需要倒序添加以保持正确顺序
                        for (int i = updatedNotifications.size() - 1; i >= 0; i--) {
                            redisTemplate.opsForList().leftPush(userKey, updatedNotifications.get(i));
                        }
                        // 设置过期时间
                        redisTemplate.expire(userKey, java.time.Duration.ofDays(30));
                    }
                    
                    // 如果删除的是未读通知，减少未读计数
                    if (!deletedNotification.getIsRead()) {
                        redisTemplate.opsForValue().decrement(countKey);
                    }
                    
                    return Result.ok("删除成功");
                } else {
                    return Result.fail("通知不存在");
                }
            } else {
                return Result.fail("通知列表为空");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("删除失败: " + e.getMessage());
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
            
            // 删除所有通知
            redisTemplate.delete(userKey);
            redisTemplate.delete(countKey);
            
            return Result.ok("清空成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.fail("清空失败");
        }
    }
}
