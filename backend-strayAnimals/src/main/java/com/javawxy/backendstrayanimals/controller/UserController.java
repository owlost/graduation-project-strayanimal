package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UpdateLocationRequest;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.utils.Constants;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private IUserService userService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * send varication code
     */
    @PostMapping("sendCode")
    public Result sendCode(@RequestParam("phone") String phone) {
        // Send code and save
        return userService.sendCode(phone);
    }

    /**
     * verify code and login or register
     */
    @PostMapping("login")
    public Result login(@RequestBody LoginDTO loginDTO) {
        return userService.login(loginDTO);
    }

    /**
     * Get current logged user info, return success if found
     * @return
     */
    @GetMapping("/me")
    public Result me() {
        UserDTO user = ThreadLocalUtil.getUser();
        return  Result.ok(user);
    }

    @PostMapping("/logout")
    public Result logout(HttpServletRequest request) {
        String token = request.getHeader("authorization");
        if (token != null) {
            String key = Constants.LOGIN_USER_KEY + token;
            redisTemplate.delete(key);
        }
        return Result.ok();
    }

    @PostMapping("/become_volunteer")
    public Result becomeVolunteer(@RequestHeader("Authorization") String token) {
        return userService.becomeVolunteer(token);
    }

    @GetMapping("/location")
    public Result getUserLocation() {
        UserDTO user = ThreadLocalUtil.getUser();
        return userService.getUserLocation(user.getId());
    }


    @PutMapping("/location")
    public Result updateLocation(@RequestBody UpdateLocationRequest request) {
        UserDTO user = ThreadLocalUtil.getUser();
        return userService.updateLocation(user.getId(), request.getLatitude(), request.getLongitude());
    }

    /**
     * Get user statistics
     */
    @GetMapping("/stats")
    public Result getUserStats() {
        UserDTO user = ThreadLocalUtil.getUser();
        if (user == null) {
            return Result.fail("User not logged in");
        }
        return userService.getUserStats(user.getId());
    }
}
