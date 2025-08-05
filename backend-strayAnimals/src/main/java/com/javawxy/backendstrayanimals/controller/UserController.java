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
        //send code and save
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
     * 查询当前登录用户的信息 如果有返回 就成功
     * @return
     */
    @GetMapping("/me")
    public Result me() {
        UserDTO user = ThreadLocalUtil.getUser();
        return  Result.ok(user);
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result logout(HttpServletRequest request) {
        String token = request.getHeader("authorization");
        if (token != null) {
            String key = Constants.LOGIN_USER_KEY + token;
            redisTemplate.delete(key);
        }
        return Result.ok();
    }

    /**
     * 成为志愿者
     */
    @PostMapping("/become_volunteer")
    public Result becomeVolunteer(@RequestHeader("Authorization") String token) {
        return userService.becomeVolunteer(token);
    }

    /**
     * 获取用户位置
     */
    @GetMapping("/location")
    public Result getUserLocation() {
        UserDTO user = ThreadLocalUtil.getUser();
        return userService.getUserLocation(user.getId());
    }

    /**
     * 更新用户位置
     */
    @PutMapping("/location")
    public Result updateLocation(@RequestBody UpdateLocationRequest request) {
        UserDTO user = ThreadLocalUtil.getUser();
        return userService.updateLocation(user.getId(), request.getLatitude(), request.getLongitude());
    }

    /**
     * 获取用户统计信息（志愿时长等）
     */
    @GetMapping("/stats")
    public Result getUserStats() {
        UserDTO user = ThreadLocalUtil.getUser();
        if (user == null) {
            return Result.fail("用户未登录");
        }
        return userService.getUserStats(user.getId());
    }
}
