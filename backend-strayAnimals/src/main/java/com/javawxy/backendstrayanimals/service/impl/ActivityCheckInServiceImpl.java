package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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
import java.util.HashMap;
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
            currentUser = ThreadLocalUtil.getUser();
            Integer userId = currentUser.getId();

            if (!"VOLUNTEER".equals(currentUser.getRole())) {
                return Result.fail("Only volunteer can check in");
            }

            GroupActivity activity = groupActivityService.getById(activityId);
            if (activity == null) {
                return Result.fail("The activity does not exist");
            }
            
            // already signup?
            Long signupCount = activitySignupMapper.selectCount(
                new QueryWrapper<ActivitySignup>()
                    .eq("user_id", userId).eq("activity_id", activityId)
            );
            if (signupCount == 0) {
                return Result.fail("You have not signed up for this activity and cannot check in");
            }
            
            // 5. time
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(activity.getStartTime())) {
                return Result.fail("not started yet and cannot be checked in");
            }
            if (now.isAfter(activity.getEndTime())) {
                return Result.fail("has ended and cannot be checked in");
            }
            
            // 6. 检查是否已经签到过
            Long checkInCount = this.count(
                new QueryWrapper<ActivityCheckIn>()
                    .eq("user_id", userId)
                    .eq("activity_id", activityId)
            );
            if (checkInCount > 0) {
                return Result.fail("already checked in for this activity");
            }

            if (activity.getLatitude() == null || activity.getLongitude() == null) {
                return Result.fail("no location information");
            }
            
            // 使用Redis GEO计算距离
            double distance = calculateDistanceByRedisGEO(activityId, activity.getActivityTypeId(), userLatitude, userLongitude);
            
            if (distance < 0) { // 计算失败
                return Result.fail("Unable to verify location, please try again later");
            }
            
            if (distance > 500) { // 500米限制
                return Result.fail(String.format("too far from the activity location (%.0f meters)", distance));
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
                new QueryWrapper<VolunteerLog>()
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
            return Result.fail("Check-in failed: " + e.getMessage());
        }
    }

    @Override
    public Result getCheckInStatus(Integer activityId) {
        try {
            UserDTO currentUser = ThreadLocalUtil.getUser();
            
            // 检查是否已签到
            ActivityCheckIn checkIn = this.getOne(
                new QueryWrapper<ActivityCheckIn>()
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

    private double calculateDistanceByRedisGEO(Integer activityId, Integer activityTypeId, Double userLatitude, Double userLongitude) {
        try {
            String key = GROUPACTIVITY_GEO_KEY + activityTypeId;
            String activityIdStr = activityId.toString();
//add to redis
            String tempUserKey = "temp_user_" + System.currentTimeMillis();
            Point userLocation = new Point(userLongitude, userLatitude);
            stringRedisTemplate.opsForGeo().add(key, userLocation, tempUserKey);
            // caculate
            Distance distance = stringRedisTemplate.opsForGeo().distance(key, activityIdStr, tempUserKey);
            // clear
            stringRedisTemplate.opsForGeo().remove(key, tempUserKey);
            if (distance != null) {
                double distanceInMeters = distance.getValue();
                return distanceInMeters;
            } else {
                System.out.println("no distance in calculate");
                return -1;
            }
        } catch (Exception e) {
            System.out.println("no distance in calculate");
            return -1;
        }
    }
}
