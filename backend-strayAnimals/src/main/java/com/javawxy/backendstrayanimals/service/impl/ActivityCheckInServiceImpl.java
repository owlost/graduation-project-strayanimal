package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.ActivityCheckInMapper;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.mapper.VolunteerLogMapper;
import com.javawxy.backendstrayanimals.pojo.*;
import com.javawxy.backendstrayanimals.service.IActivityCheckInService;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.javawxy.backendstrayanimals.utils.Constants.GROUPACTIVITY_GEO_KEY;

@Slf4j
@Service
public class ActivityCheckInServiceImpl extends ServiceImpl<ActivityCheckInMapper, ActivityCheckIn> implements IActivityCheckInService {

    @Autowired
    private IGroupActivityService groupActivityService;
    
    @Autowired
    private ActivitySignupMapper activitySignupMapper;
    
    @Autowired
    private VolunteerLogMapper volunteerLogMapper;
    
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional
    public Result checkIn(Integer activityId, Double userLatitude, Double userLongitude) {
        UserDTO currentUser = null;
        try {
            // 1. 获取当前用户
            currentUser = ThreadLocalUtil.getUser();
            Integer userId = currentUser.getId();
            
            // 2. 验证用户是否为志愿者
            if (!"VOLUNTEER".equals(currentUser.getRole())) {
                return Result.fail("Only certified volunteers can check in");
            }
            
            // 3. 获取活动信息
            GroupActivity activity = groupActivityService.getById(activityId);
            if (activity == null) {
                return Result.fail("The activity does not exist");
            }
            
            // 4. 验证用户是否已报名该活动
            Long signupCount = activitySignupMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivitySignup>()
                    .eq("user_id", userId).eq("activity_id", activityId)
            );
            if (signupCount == 0) {
                return Result.fail("You have not signed up for this activity and cannot check in");
            }
            
            // 5. 验证活动时间（活动期间内才能签到）
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(activity.getStartTime())) {
                return Result.fail("The activity has not started yet and cannot be checked in");
            }
            if (now.isAfter(activity.getEndTime())) {
                return Result.fail("The activity has ended and cannot be checked in");
            }
            
            // 6. 检查是否已经签到过
            Long checkInCount = this.count(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivityCheckIn>()
                    .eq("user_id", userId)
                    .eq("activity_id", activityId)
            );
            if (checkInCount > 0) {
                return Result.fail("You have already checked in for this activity");
            }
            
            // 7. 验证地理位置（距离活动地点500米内）
            if (activity.getLatitude() == null || activity.getLongitude() == null) {
                return Result.fail("Incomplete activity location information, unable to verify location");
            }
            
            // 使用Redis GEO计算距离
            double distance = calculateDistanceByRedisGEO(activityId, activity.getActivityTypeId(), userLatitude, userLongitude);
            
            if (distance < 0) { // 计算失败
                return Result.fail("Unable to verify location, please try again later");
            }
            
            if (distance > 500) { // 500米限制
                return Result.fail(String.format("You are too far from the activity location (%.0f meters), please check in at the activity site", distance));
            }
            
            // 8. 记录签到信息
            ActivityCheckIn checkIn = new ActivityCheckIn();
            checkIn.setUserId(userId);
            checkIn.setActivityId(activityId);
            checkIn.setCheckInTime(now);
            checkIn.setCheckInType("IN"); // 使用允许的值
            checkIn.setNote(String.format("Volunteer check-in, %.0f meters from the activity location", distance));
            
            this.save(checkIn);
            
            // 9. 记录志愿者时长到VolunteerLog
            VolunteerLog volunteerLog = new VolunteerLog();
            volunteerLog.setUserId(userId);
            volunteerLog.setLogDate(LocalDate.now());
            volunteerLog.setAwardedHours(activity.getVolunteerHoursCredit().doubleValue());
            volunteerLog.setActivityDescription(activity.getTitle());
            volunteerLog.setSourceType("GROUP_ACTIVITY");
            volunteerLog.setSourceId(activityId);
            volunteerLog.setCreateTime(now);
            
            volunteerLogMapper.insert(volunteerLog);
            
            // 10. 计算用户当前总志愿时长
            Double totalHours = volunteerLogMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<VolunteerLog>()
                    .eq("user_id", userId)
            ).stream().mapToDouble(VolunteerLog::getAwardedHours).sum();
            
            log.info("User {} successfully checked in for activity {}, gained {} volunteer hours, total {} hours", userId, activityId, activity.getVolunteerHoursCredit(), totalHours);
            
            Map<String, Object> result = new HashMap<>();
            result.put("checkInId", checkIn.getId());
            result.put("awardedHours", activity.getVolunteerHoursCredit());
            result.put("totalHours", totalHours);
            result.put("distance", Math.round(distance));
            
            return Result.ok(result);
            
        } catch (Exception e) {
            log.error("Check-in failed: activityId={}, userId={}", activityId, currentUser != null ? currentUser.getId() : "unknown", e);
            return Result.fail("Check-in failed: " + e.getMessage());
        }
    }

    @Override
    public Result getCheckInStatus(Integer activityId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            
            // 检查是否已签到
            ActivityCheckIn checkIn = this.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivityCheckIn>()
                    .eq("user_id", currentUser.getId())
                    .eq("activity_id", activityId)
            );
            
            Map<String, Object> status = new HashMap<>();
            status.put("hasCheckedIn", checkIn != null);
            if (checkIn != null) {
                status.put("checkInTime", checkIn.getCheckInTime());
                status.put("note", checkIn.getNote());
            }
            
            return Result.ok(status);
            
        } catch (Exception e) {
            log.error("Failed to get check-in status: activityId={}", activityId, e);
            return Result.fail("Failed to get check-in status");
        }
    }

    @Override
    public Result getMyCheckedInActivities() {
        // 获取当前登录用户信息
        UserDTO currentUser = ThreadLocalUtil.getUser();
        if (currentUser == null) {
            return Result.fail("User not logged in");
        }
        
        Integer userId = currentUser.getId();
        
        // 查询用户的所有签到记录，并联查活动详情
        List<ActivityCheckIn> checkIns = this.list(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivityCheckIn>()
                .eq("user_id", userId)
                .orderByDesc("check_in_time")
        );
        
        // 获取活动详情
        List<GroupActivity> activities = new ArrayList<>();
        for (ActivityCheckIn checkIn : checkIns) {
            GroupActivity activity = groupActivityService.getById(checkIn.getActivityId());
            if (activity != null) {
                activities.add(activity);
            }
        }
        
        return Result.ok(activities);
    }
    
    /**
     * 使用Redis GEO计算用户到活动地点的距离（米）
     * 参考ApplicationTests中的实现方式
     */
    private double calculateDistanceByRedisGEO(Integer activityId, Integer activityTypeId, Double userLatitude, Double userLongitude) {
        try {
            // 构建Redis key，和ApplicationTests中的方式一致
            String key = GROUPACTIVITY_GEO_KEY + activityTypeId;
            String activityIdStr = activityId.toString();
            
            // 临时添加用户位置到Redis GEO中
            String tempUserKey = "temp_user_" + System.currentTimeMillis();
            Point userLocation = new Point(userLongitude, userLatitude);
            stringRedisTemplate.opsForGeo().add(key, userLocation, tempUserKey);
            
            // 计算距离
            Distance distance = stringRedisTemplate.opsForGeo().distance(key, activityIdStr, tempUserKey);
            
            // 清理临时用户位置
            stringRedisTemplate.opsForGeo().remove(key, tempUserKey);
            
            if (distance != null) {
                double distanceInMeters = distance.getValue();
                log.info("Redis GEO calculated distance: {} meters", distanceInMeters);
                return distanceInMeters;
            } else {
                log.error("Failed to calculate distance using Redis GEO for activity: {}", activityId);
                return -1; // 返回-1表示计算失败
            }
        } catch (Exception e) {
            log.error("Error calculating distance using Redis GEO: {}", e.getMessage(), e);
            return -1; // 返回-1表示计算失败
        }
    }
}
