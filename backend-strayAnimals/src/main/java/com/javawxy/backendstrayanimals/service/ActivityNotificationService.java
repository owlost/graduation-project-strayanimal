package com.javawxy.backendstrayanimals.service;

import com.javawxy.backendstrayanimals.dto.NotificationData;
import com.javawxy.backendstrayanimals.pojo.ActivitySignup;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 活动通知服务
 * 负责处理活动相关的各种通知
 */
@Service
public class ActivityNotificationService {
    
    @Autowired
    private NotificationDelayQueue delayQueue;
    
    @Autowired
    private NotificationProcessor notificationProcessor;
    
    /**
     * 用户报名活动时，设置相关通知
     */
    public void scheduleActivityNotifications(ActivitySignup signup, GroupActivity activity) {
        String userId = signup.getUserId().toString();
        String activityId = activity.getId().toString();
        LocalDateTime now = LocalDateTime.now();
        
        // 报名成功通知（立即发送）
        NotificationData signupSuccess = createNotification(
            userId,
            activityId,
            "SIGNUP_SUCCESS",
            "Registration Successful",
            "You have successfully registered for the activity \"" + activity.getTitle() + "\"! Activity time: " + 
            activity.getStartTime().getMonth().name().substring(0, 3) + " " + 
            activity.getStartTime().getDayOfMonth() + " " +
            activity.getStartTime().getHour() + ":" + 
            String.format("%02d", activity.getStartTime().getMinute()),
            createActivityExtraData(activity)
        );
        notificationProcessor.processImmediateNotification(signupSuccess);
        
        // 活动前24小时提醒
        LocalDateTime reminderTime24h = activity.getStartTime().minusDays(1);
        if (reminderTime24h.isAfter(now)) {
            // 24小时提醒时间还没到，正常延时发送
            NotificationData dayBeforeReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_24H",
                "Activity Reminder",
                "The activity \"" + activity.getTitle() + "\" you registered for will be held tomorrow. Please attend on time! Location: " + activity.getLocationText(),
                createActivityExtraData(activity)
            );
            
            long delaySeconds = Duration.between(now, reminderTime24h).getSeconds();
            System.out.println("24小时提醒设置: 当前时间=" + now + ", 提醒时间=" + reminderTime24h + ", 延时=" + delaySeconds + "秒");
            delayQueue.addDelayedNotification(dayBeforeReminder, delaySeconds);
        } else if (activity.getStartTime().isAfter(now)) {
            // 24小时提醒时间已过，但活动还没开始，立即发送提醒
            NotificationData immediateReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_IMMEDIATE",
                "Activity Reminder (Immediate)",
                "The activity \"" + activity.getTitle() + "\" you just registered for is about to start! Start time: " + 
                activity.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")) + 
                ", Location: " + activity.getLocationText(),
                createActivityExtraData(activity)
            );
            
            System.out.println("立即发送活动提醒: 当前时间=" + now + ", 活动开始时间=" + activity.getStartTime() + " (24小时提醒时间已过)");
            notificationProcessor.processImmediateNotification(immediateReminder);
        } else {
            System.out.println("24小时提醒跳过: 活动已结束 - 当前时间=" + now + ", 活动开始时间=" + activity.getStartTime());
        }
        
        // 活动开始前30分钟提醒
        LocalDateTime reminderTime30min = activity.getStartTime().minusMinutes(30);
        if (reminderTime30min.isAfter(now)) {
            NotificationData thirtyMinReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_30MIN",
                "Activity Starting Soon",
                "The activity \"" + activity.getTitle() + "\" you registered for will start in 30 minutes! Please leave now.",
                createActivityExtraData(activity)
            );
            
            long delaySeconds = Duration.between(now, reminderTime30min).getSeconds();
            System.out.println("30分钟提醒设置: 当前时间=" + now + ", 提醒时间=" + reminderTime30min + ", 延时=" + delaySeconds + "秒");
            delayQueue.addDelayedNotification(thirtyMinReminder, delaySeconds);
        } else {
            System.out.println("30分钟提醒跳过: 提醒时间已过 - 当前时间=" + now + ", 应提醒时间=" + reminderTime30min);
        }
    }
    
    /**
     * 创建通知对象
     */
    private NotificationData createNotification(String userId, String activityId, String type, 
                                              String title, String content, Map<String, Object> extraData) {
        NotificationData notification = new NotificationData();
        notification.setUserId(userId);
        notification.setActivityId(activityId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setCreateTime(LocalDateTime.now());
        notification.setIsRead(false);
        notification.setExtraData(extraData);
        return notification;
    }
    
    /**
     * 创建活动扩展数据
     */
    private Map<String, Object> createActivityExtraData(GroupActivity activity) {
        Map<String, Object> extraData = new HashMap<>();
        extraData.put("activityTitle", activity.getTitle());
        extraData.put("startTime", activity.getStartTime());
        extraData.put("endTime", activity.getEndTime());
        extraData.put("location", activity.getLocationText());
        extraData.put("longitude", activity.getLongitude());
        extraData.put("latitude", activity.getLatitude());
        return extraData;
    }
}
