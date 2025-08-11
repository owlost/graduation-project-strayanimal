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
            "报名成功",
            "您已成功报名活动\"" + activity.getTitle() + "\"！活动时间：" + 
            activity.getStartTime().getMonth().getValue() + "月" + 
            activity.getStartTime().getDayOfMonth() + "日 " +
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
                "活动提醒",
                "您报名的活动\"" + activity.getTitle() + "\"将在明天举行，请准时参加！地点：" + activity.getLocationText(),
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
                "活动提醒（立即）",
                "您刚刚报名的活动\"" + activity.getTitle() + "\"即将举行！开始时间：" + 
                activity.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")) + 
                "，地点：" + activity.getLocationText(),
                createActivityExtraData(activity)
            );
            
            System.out.println("立即发送活动提醒: 当前时间=" + now + ", 活动开始时间=" + activity.getStartTime() + " (24小时提醒时间已过)");
            notificationProcessor.processImmediateNotification(immediateReminder);
        } else {
            System.out.println("24小时提醒跳过: 活动已结束 - 当前时间=" + now + ", 活动开始时间=" + activity.getStartTime());
        }
        
        // 活动开始前2小时提醒
        LocalDateTime reminderTime2h = activity.getStartTime().minusHours(2);
        if (reminderTime2h.isAfter(now)) {
            NotificationData twoHourReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_2H",
                "活动即将开始",
                "您报名的活动\"" + activity.getTitle() + "\"将在2小时后开始！请准备出发。地点：" + activity.getLocationText(),
                createActivityExtraData(activity)
            );
            
            long delaySeconds = Duration.between(now, reminderTime2h).getSeconds();
            System.out.println("2小时提醒设置: 当前时间=" + now + ", 提醒时间=" + reminderTime2h + ", 延时=" + delaySeconds + "秒");
            delayQueue.addDelayedNotification(twoHourReminder, delaySeconds);
        } else {
            System.out.println("2小时提醒跳过: 提醒时间已过 - 当前时间=" + now + ", 应提醒时间=" + reminderTime2h);
        }
        
        // 活动开始前30分钟提醒
        LocalDateTime reminderTime30min = activity.getStartTime().minusMinutes(30);
        if (reminderTime30min.isAfter(now)) {
            NotificationData thirtyMinReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_30MIN",
                "活动马上开始",
                "您报名的活动\"" + activity.getTitle() + "\"将在30分钟后开始！请立即出发。",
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
     * 活动取消通知
     */
    public void notifyActivityCancelled(String userId, GroupActivity activity, String reason) {
        NotificationData cancelNotification = createNotification(
            userId,
            activity.getId().toString(),
            "ACTIVITY_CANCELLED",
            "活动取消通知",
            "很抱歉，您报名的活动\"" + activity.getTitle() + "\"已被取消。原因：" + reason,
            createActivityExtraData(activity)
        );
        
        notificationProcessor.processImmediateNotification(cancelNotification);
    }
    
    /**
     * 活动时间变更通知
     */
    public void notifyActivityTimeChanged(String userId, GroupActivity activity, LocalDateTime oldTime) {
        NotificationData timeChangeNotification = createNotification(
            userId,
            activity.getId().toString(),
            "ACTIVITY_TIME_CHANGED",
            "活动时间变更",
            "您报名的活动\"" + activity.getTitle() + "\"的时间已变更。新时间：" + 
            activity.getStartTime().getMonth().getValue() + "月" + 
            activity.getStartTime().getDayOfMonth() + "日 " +
            activity.getStartTime().getHour() + ":" + 
            String.format("%02d", activity.getStartTime().getMinute()),
            createActivityExtraData(activity)
        );
        
        notificationProcessor.processImmediateNotification(timeChangeNotification);
    }
    
    /**
     * 活动结束后感谢通知
     */
    public void scheduleThankYouNotification(String userId, GroupActivity activity) {
        NotificationData thankYou = createNotification(
            userId,
            activity.getId().toString(),
            "ACTIVITY_THANK_YOU",
            "感谢您的参与",
            "感谢您参与活动\"" + activity.getTitle() + "\"！您的爱心行动为流浪动物带来了温暖。",
            createActivityExtraData(activity)
        );
        
        // 活动结束后1小时发送感谢通知
        LocalDateTime sendTime = activity.getEndTime().plusHours(1);
        long delaySeconds = Duration.between(LocalDateTime.now(), sendTime).getSeconds();
        
        if (delaySeconds > 0) {
            delayQueue.addDelayedNotification(thankYou, delaySeconds);
        } else {
            // 如果活动已结束，立即发送
            notificationProcessor.processImmediateNotification(thankYou);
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
