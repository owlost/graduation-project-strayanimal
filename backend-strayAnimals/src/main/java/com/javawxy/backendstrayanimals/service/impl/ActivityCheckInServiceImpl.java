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
            
            // 5. Check time
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(activity.getStartTime())) {
                return Result.fail("not started yet and cannot be checked in");
            }
            if (now.isAfter(activity.getEndTime())) {
                return Result.fail("has ended and cannot be checked in");
            }
            
            // 6. Check if already checked in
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
            
            // Use Redis GEO to calculate distance
            double distance = calculateDistanceByRedisGEO(activityId, activity.getActivityTypeId(), userLatitude, userLongitude);
            
            if (distance < 0) { // Calculation failed
                return Result.fail("Unable to verify location, please try again later");
            }
            
            if (distance > 500) { // 500 meter limit
                return Result.fail(String.format("too far from the activity location (%.0f meters)", distance));
            }
            
            // 8. Record check-in info
            ActivityCheckIn checkIn = new ActivityCheckIn();
            checkIn.setUserId(userId);
            checkIn.setActivityId(activityId);
            checkIn.setCheckInTime(now);
            checkIn.setCheckInType("IN"); // Use allowed value
            checkIn.setNote(String.format("Volunteer check-in, %.0f meters from the activity location", distance));
            
            this.save(checkIn);
            
            // 9. Record volunteer hours to VolunteerLog
            VolunteerLog volunteerLog = new VolunteerLog();
            volunteerLog.setUserId(userId);
            volunteerLog.setLogDate(LocalDate.now());
            volunteerLog.setAwardedHours(activity.getVolunteerHoursCredit().doubleValue());
            volunteerLog.setActivityDescription(activity.getTitle());
            volunteerLog.setSourceType("GROUP_ACTIVITY");
            volunteerLog.setSourceId(activityId);
            volunteerLog.setCreateTime(now);
            
            volunteerLogMapper.insert(volunteerLog);
            
            // 10. Calculate user total volunteer hours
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
            
            // Check if already checked in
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
// Add to redis
            String tempUserKey = "temp_user_" + System.currentTimeMillis();
            Point userLocation = new Point(userLongitude, userLatitude);
            stringRedisTemplate.opsForGeo().add(key, userLocation, tempUserKey);
            // Calculate
            Distance distance = stringRedisTemplate.opsForGeo().distance(key, activityIdStr, tempUserKey);
            // Clear
            stringRedisTemplate.opsForGeo().remove(key, tempUserKey);
            if (distance != null) {
                double distanceInMeters = distance.getValue();
                return distanceInMeters;
            } else {
                System.out.println("No distance in calculation");
                return -1;
            }
        } catch (Exception e) {
            System.out.println("No distance in calculation");
            return -1;
        }
    }
}
