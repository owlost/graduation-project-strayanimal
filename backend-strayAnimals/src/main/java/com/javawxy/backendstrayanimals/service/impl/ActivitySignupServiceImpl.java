package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.pojo.ActivitySignup;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.service.ActivityNotificationService;
import com.javawxy.backendstrayanimals.service.IActivitySignupService;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

@Service
public class ActivitySignupServiceImpl extends ServiceImpl<ActivitySignupMapper, ActivitySignup> implements IActivitySignupService {
    @Resource
    private IGroupActivityService groupActivityService;
    
    @Autowired
    private ActivityNotificationService activityNotificationService;

    @Override
    public Result enrollActivity(Integer activityId) {
        //1. Query activity by id
        GroupActivity groupActivity = groupActivityService.getById(activityId);
        //2. Check if the activity is within the signup time range (cannot sign up if the activity has already started)
        LocalDateTime startTime = groupActivity.getStartTime();
        if (LocalDateTime.now().isAfter(startTime)) {
            // The current time is after the activity start time, cannot sign up
            return Result.fail("This activity has started. You can no longer sign up");
        }
        //3. available slot is sufficent?
        if (groupActivity.getAvailableSlots() < 1) {
            return Result.fail("no slots");
        }
        //is current user volunteer
        UserDTO currentUser = ThreadLocalUtil.getUser();
        if (!"VOLUNTEER".equals(currentUser.getRole())) {
            return Result.fail("Only volunteer can enroll, plz go my page to become volunteer");
        }
        Integer userId = currentUser.getId();
        // lock  same user only, no need to use a global lock for all users as it will reduce efficiency
        // Make sure the transaction is completed before the next thread enters
        synchronized (userId.toString().intern()) {
            // avoid Spring Boot transaction failure issues
            IActivitySignupService o =(IActivitySignupService) AopContext.currentProxy();
            return o.creatSignupItem(activityId, userId);
        }
    }


    /**
    * The lock is added in the main code  not this method
    * because it is risky if the lock is released before the transaction is committed.
     */
    @Transactional
    public Result creatSignupItem(Integer activityId, Integer userId) {
        //if already signed up
            Long count = query().eq("user_id", userId).eq("activity_id", activityId).count();
            if (count > 0) {
                return Result.fail("u have already enrolled.");
            }
            //4. reduce in db
            boolean success = groupActivityService.update().setSql("available_slots = available_slots - 1")
                    .eq("id", activityId).gt("available_slots", 0) //make sure >0
                    .update();
            if (!success) {
                return Result.fail("fail reduce");
            }
            //5. add data in sign up table
            ActivitySignup activitySignup = new ActivitySignup();
            activitySignup.setUserId(userId);
            activitySignup.setActivityId(activityId);
            activitySignup.setSignupTime(LocalDateTime.now());
            activitySignup.setStatus("SIGNED_UP");
            this.save(activitySignup);
            
            // notification
            GroupActivity activity = groupActivityService.getById(activityId);
            activityNotificationService.scheduleActivityNotifications(activitySignup, activity);

            return Result.ok(activitySignup.getId());
        }

}
