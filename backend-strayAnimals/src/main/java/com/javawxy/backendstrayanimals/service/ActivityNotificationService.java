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

@Service
public class ActivityNotificationService {
    
    @Autowired
    private NotificationDelayQueue delayQueue;
    
    @Autowired
    private NotificationProcessor notificationProcessor;

    public void scheduleActivityNotifications(ActivitySignup signup, GroupActivity activity) {
        String userId = signup.getUserId().toString();
        String activityId = activity.getId().toString();
        LocalDateTime now = LocalDateTime.now();
        //sign up successfully, notify now
        NotificationData signupSuccess = createNotification(
            userId,
            activityId,
            "SIGNUP_SUCCESS",
            "Registration Successful",
            "registered for the activity  " + activity.getTitle() + " ! Activity time: " +
            activity.getStartTime().getMonth().name().substring(0, 3) + " " + 
            activity.getStartTime().getDayOfMonth() + " " +
            activity.getStartTime().getHour() + ":" + 
            String.format("%02d", activity.getStartTime().getMinute()),
            createActivityExtraData(activity)
        );
        // send
        notificationProcessor.processImmediateNotification(signupSuccess);

        // 24h reminder
        LocalDateTime reminderTime24h = activity.getStartTime().minusDays(1);
        if (reminderTime24h.isAfter(now)) {
            // not in time, delay notify
            NotificationData dayBeforeReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_24H",
                "Activity Reminder",
                "The activity " + activity.getTitle() + "you registered for will be held tomorrow. Please attend on time! Location: " + activity.getLocationText(),
                createActivityExtraData(activity)
            );
            //current time to reminder time (second)
            long delaySeconds = Duration.between(now, reminderTime24h).getSeconds();
            System.out.println("24h reminder: " + now + ", reminder time=" + reminderTime24h + ", delay=" + delaySeconds + " seconds");
            //add in delay queue
            delayQueue.addDelayedNotification(dayBeforeReminder, delaySeconds);
        } else if (activity.getStartTime().isAfter(now)) {
            // if after time. notify immeditly
            NotificationData immediateReminder = createNotification(
                userId,
                activityId,
                "ACTIVITY_REMINDER_IMMEDIATE",
                "Activity Reminder (Immediate)",
                "The activity " + activity.getTitle() + "you just registered for is about to start! Start time: " +
                activity.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")) +
                ", Location: " + activity.getLocationText(),
                createActivityExtraData(activity)
            );

            System.out.println("immediate reminder: " + now + ", reminder time=" + activity.getStartTime() + " (24h reminder time passed)");
            notificationProcessor.processImmediateNotification(immediateReminder);
        } else {
            System.out.println("notify fail");
        }
    }
    
    /**
     * notification data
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
     * activity extra data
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
