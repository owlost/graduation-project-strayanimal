package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.pojo.ActivitySignup;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.service.IActivitySignupService;
import com.javawxy.backendstrayanimals.service.IActivityTypeService;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
@Service
public class ActivitySignupServiceImpl extends ServiceImpl<ActivitySignupMapper, ActivitySignup> implements IActivitySignupService {
    @Resource
    private IGroupActivityService groupActivityService;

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
        if(!ThreadLocalUtil.getUser().getRole().equals("VOLUNTEER")){
            return Result.fail("Only volunteer can enroll, plz go my page to become volunteer");
        }

        return creatSignupItem(activityId);
    }

    @Transactional
    public synchronized Result creatSignupItem(Integer activityId) {
        //判断当前用户有没有报名过(如果已经报名了就无法再次报名)
        Integer userId = ThreadLocalUtil.getUser().getId();
        Long count = query().eq("user_id", userId).eq("activity_id", activityId).count();
        if(count > 0){
            return Result.fail("u have already enrolled.");
        }
        //4. 减去名额
        boolean success = groupActivityService.update().setSql("available_slots = available_slots - 1")
                .eq("id", activityId).gt("available_slots", 0) //一定要确保大于0
                .update();
        if(!success){
            return Result.fail("fail reduce");
        }
        //5. 在报名表中添加数据(报名成功)
        ActivitySignup activitySignup = new ActivitySignup();
        activitySignup.setUserId(userId);
        activitySignup.setActivityId(activityId);
        activitySignup.setSignupTime(LocalDateTime.now());
        activitySignup.setStatus("SIGNED_UP");
        this.save(activitySignup);
        //5. 返回报名表的条目的id
        return Result.ok(activitySignup.getId());
    }
}
