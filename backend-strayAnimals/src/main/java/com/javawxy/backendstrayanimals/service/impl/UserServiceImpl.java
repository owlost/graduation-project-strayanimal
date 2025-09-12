package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.UserMapper;
import com.javawxy.backendstrayanimals.mapper.VolunteerLogMapper;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.pojo.VolunteerLog;
import com.javawxy.backendstrayanimals.pojo.ActivitySignup;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.utils.RegexEditor;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static com.javawxy.backendstrayanimals.utils.Constants.*;
import static com.javawxy.backendstrayanimals.utils.Constants.LOGIN_USER_KEY;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private VolunteerLogMapper volunteerLogMapper;
    @Autowired
    private ActivitySignupMapper activitySignupMapper;

    /**
     * send code
     * @param phone
     * @return
     */
    @Override
    public Result sendCode(String phone) {
        if (phone == null || !phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        
        // Check if test phone number
        if (TEST_MODE && TEST_PHONE_NUMBERS.contains(phone)) {
            log.info("Test phone {} requested verification code, returned fixed test code: {}", phone, TEST_CODE);
            stringRedisTemplate.opsForValue().set(LOGIN_CODE_PREFIX + phone, TEST_CODE, LOGIN_CODE_TIME, TimeUnit.MINUTES);
            return Result.ok(TEST_CODE);
        }
        
        Random random = new Random();
        int codeRandom = 100000 + random.nextInt(900000);
        String code = String.valueOf(codeRandom);

        // Mock sending code
        System.out.println("the code is: " + code);
// Save in redis and set expired time in minutes.
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_PREFIX + phone, code, LOGIN_CODE_TIME, TimeUnit.MINUTES);
        return Result.ok(code);
    }

    /**
     * login
     * @param loginDTO
     * @return
     */
    @Override
    public Result login(LoginDTO loginDTO) {
        // Get phone number
        String phone = loginDTO.getPhoneNumber();
        // Validate phone number
        if (!phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        
        // Test mode or whitelist phone number, skip verification code check
        boolean isTestPhone = TEST_MODE && TEST_PHONE_NUMBERS.contains(phone);
        if (!isTestPhone) {
            // Check if verification code is correct
            String redisCode = stringRedisTemplate.opsForValue().get(LOGIN_CODE_PREFIX + phone);
            if (loginDTO.getCode() == null ||redisCode == null || redisCode.isEmpty() || !redisCode.equals(loginDTO.getCode())) {
                return Result.fail("false code");
            }
        } else {
            log.info("Test phone {} bypassed verification code check", phone);
            // If Redis cleanup needed, can add here
        }
        
        // Check if phone number exists in database
        User user = query().eq("phone_number", phone).one();
        System.out.println(" login: User from db" + user);

        if (user == null) {
// If user does not exist, create new user and assign to user
            user = creatWithPhone(phone);
        }
        System.out.println("Print user got in loginImpl" + user);
// Convert User to UserDTO
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        // Save user to session (user always has value at this point)
        //session.setAttribute("user", userDTO);
// Save user info to Redis
// 1. Generate random token as login token
//        String s = UUID.randomUUID().toString();
        String token = UUID.randomUUID().toString(true);
// 2. Convert User object to Hash, must convert to map to put all values in Hash!
// Use BeanUtil.beanToMap here
        Map<String, Object> stringObjectMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create()
                        .setIgnoreNullValue(true)
                        .setIgnoreError(true)
                        .setFieldValueEditor((fieldName, fieldValue) -> {
                            return fieldValue == null ? "" : fieldValue.toString();
                        }));
// 3. Store
        String tokenKey = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().putAll(tokenKey, stringObjectMap);
// Set token expiration time
        stringRedisTemplate.expire(tokenKey, LOGIN_USER_TTL, TimeUnit.MINUTES);
// Must return token here!!!!!!!!!!!!!!!!!!! --> give to frontend to save in browser
        return Result.ok(token);
    }

    @Override
    public Result becomeVolunteer(String token) {
        // 1. Get current logged user ID
        UserDTO currentUserDTO = ThreadLocalUtil.getUser();
        if (currentUserDTO == null) {
            return Result.fail("User not logged in");
        }
        Integer userId = currentUserDTO.getId();

        // 2. Update database
        boolean success = update().set("role", "VOLUNTEER").eq("id", userId).update();
        if (!success) {
            return Result.fail("Failed to update database");
        }

        // 3. Update Redis cache
        String redisKey = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().put(redisKey, "role", "VOLUNTEER");

        // 4. Update current ThreadLocal info to ensure immediate effect
        currentUserDTO.setRole("VOLUNTEER");
        ThreadLocalUtil.saveUser(currentUserDTO);

        return Result.ok("Congratulations, you have successfully become a volunteer!");
    }

    @Override
    public Result getUserLocation(Integer userId) {
        try {
            if (userId == null) {
                return Result.fail("User ID cannot be empty");
            }

            User user = getById(userId);
            if (user == null) {
                return Result.fail("User does not exist");
            }

            // Check if user has saved location info
            if (user.getLastKnownLatitude() != null && user.getLastKnownLongitude() != null) {
                Map<String, Double> location = new HashMap<>();
                location.put("latitude", user.getLastKnownLatitude());
                location.put("longitude", user.getLastKnownLongitude());
                return Result.ok(location);
            } else {
                return Result.fail("User has no location info");
            }
        } catch (Exception e) {
            log.error("Failed to get user location: userId={}", userId, e);
            return Result.fail("Error getting location info");
        }
    }

    @Override
    public Result updateLocation(Integer userId, Double latitude, Double longitude) {
        try {
            // Validate parameters
            if (userId == null || latitude == null || longitude == null) {
                return Result.fail("Parameters cannot be empty");
            }

            // Validate latitude and longitude range
            if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
                return Result.fail("Invalid latitude and longitude range");
            }

            // Update user location
            User user = getById(userId);
            if (user == null) {
                return Result.fail("User does not exist");
            }

            user.setLastKnownLatitude(latitude);
            user.setLastKnownLongitude(longitude);
            boolean success = updateById(user);
            if (success) {
                return Result.ok("Location updated successfully");
            } else {
                return Result.fail("Failed to update location");
            }
        } catch (Exception e) {
             return Result.fail("Error updating location");
        }
    }

    private User creatWithPhone(String phoneNumber) {
        User user = new User();
        user.setPhoneNumber(phoneNumber);
        user.setUsername("user" + RandomUtil.randomString(6));
        user.setRole("REGULAR_USER"); // 1. Keep consistent with database default value
        save(user);
        return user;
    }

    @Override
    public Result getUserStats(Integer userId) {
        try {
            if (userId == null) {
                return Result.fail("User ID cannot be empty");
            }

            // Calculate total volunteer hours
            Double totalVolunteerHours = volunteerLogMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<VolunteerLog>()
                    .eq("user_id", userId)
            ).stream().mapToDouble(VolunteerLog::getAwardedHours).sum();

            // Count registered activities
            Long activityCount = activitySignupMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ActivitySignup>()
                    .eq("user_id", userId)
            );

            // Assemble return data
            Map<String, Object> stats = new HashMap<>();
            stats.put("volunteerHours", totalVolunteerHours);
            stats.put("activityCount", activityCount);
            stats.put("rescueCount", 0);
            
            return Result.ok(stats);
            
        } catch (Exception e) {
            log.error("Failed to get user statistics: userId={}", userId, e);
            return Result.fail("Error getting statistics");
        }
    }


}
