package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private IUserService userService;

    /**
     * send varication code
     */
    @PostMapping("sendCode")
    public Result sendCode(@RequestParam("phone")String phone){
        //send code and save
        return userService.sendCode(phone);
    }

    @GetMapping("/test")
    public Result test() {
        return Result.ok("服务运行正常！");
    }
}
