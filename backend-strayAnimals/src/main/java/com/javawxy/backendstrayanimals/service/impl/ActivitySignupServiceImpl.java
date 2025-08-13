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
import java.util.ArrayList;
import java.util.List;

@Service
public class ActivitySignupServiceImpl extends ServiceImpl<ActivitySignupMapper, ActivitySignup> implements IActivitySignupService {
    @Resource
    private IGroupActivityService groupActivityService;
    
    @Autowired
    private ActivityNotificationService activityNotificationService;

    @Override
    public Result enrollActivity(Integer activityId) {
        //1. 根据id查询活动
        GroupActivity groupActivity = groupActivityService.getById(activityId);
        //2. 判断活动在不在可以报名的时间范围内(如果活动已经开始就不能报名了)
        LocalDateTime startTime = groupActivity.getStartTime();
        if (LocalDateTime.now().isAfter(startTime)) {
            //当前的时间已经在活动开始时间之后了 不能报名
            return Result.fail("This activity has started. You can no longer sign up");
        }
        //3. 判断名额是否充足
        if (groupActivity.getAvailableSlots() < 1) {
            return Result.fail("no slots");
        }
        //判断当前用户是不是志愿者(只有志愿者才能报名)
        UserDTO currentUser = ThreadLocalUtil.getUser();
        if (!"VOLUNTEER".equals(currentUser.getRole())) {
            return Result.fail("Only volunteer can enroll, plz go my page to become volunteer");
        }
        Integer userId = currentUser.getId();
        //同个用户加一把锁就行, 不然如果所有用户公用一把锁效率太低也没有必要
        //也要确保事务提交完再有下一个线程进入
        synchronized (userId.toString().intern()) {
            IActivitySignupService o =(IActivitySignupService) AopContext.currentProxy();
            return o.creatSignupItem(activityId, userId);
        }
    }


    @Transactional
    public Result creatSignupItem(Integer activityId, Integer userId) {
        //判断当前用户有没有报名过(如果已经报名了就无法再次报名)
            Long count = query().eq("user_id", userId).eq("activity_id", activityId).count();
            if (count > 0) {
                return Result.fail("u have already enrolled.");
            }
            //4. 减去名额
            boolean success = groupActivityService.update().setSql("available_slots = available_slots - 1")
                    .eq("id", activityId).gt("available_slots", 0) //一定要确保大于0
                    .update();
            if (!success) {
                return Result.fail("fail reduce");
            }
            //5. 在报名表中添加数据(报名成功)
            ActivitySignup activitySignup = new ActivitySignup();
            activitySignup.setUserId(userId);
            activitySignup.setActivityId(activityId);
            activitySignup.setSignupTime(LocalDateTime.now());
            activitySignup.setStatus("SIGNED_UP");
            this.save(activitySignup);
            
            // 获取活动信息并安排通知
            GroupActivity activity = groupActivityService.getById(activityId);
            activityNotificationService.scheduleActivityNotifications(activitySignup, activity);
            
            //5. 返回报名表的条目的id
            return Result.ok(activitySignup.getId());
        }

    @Override
    public Result getMyEnrollments() {
        // 获取当前登录用户信息
        UserDTO currentUser = ThreadLocalUtil.getUser();
        if (currentUser == null) {
            return Result.fail("用户未登录");
        }
        
        Integer userId = currentUser.getId();
        
        // 查询用户的所有报名记录，并联查活动详情
        List<ActivitySignup> signups = this.list(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivitySignup>()
                .eq("user_id", userId)
                .orderByDesc("signup_time")
        );
        
        // 获取活动详情
        List<GroupActivity> activities = new ArrayList<>();
        for (ActivitySignup signup : signups) {
            GroupActivity activity = groupActivityService.getById(signup.getActivityId());
            if (activity != null) {
                activities.add(activity);
            }
        }
        
        return Result.ok(activities);
    }

}
