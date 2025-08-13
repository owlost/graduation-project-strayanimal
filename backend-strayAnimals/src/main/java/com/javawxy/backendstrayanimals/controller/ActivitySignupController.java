package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IActivitySignupService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/activity_signup")
public class ActivitySignupController {
    @Resource
    private IActivitySignupService activitySignupService;

    @PostMapping("/enrollActivity/{id}")
    public Result enrollActivity(@PathVariable("id") Integer activityId){
        return activitySignupService.enrollActivity(activityId);
    }

    @GetMapping("/myEnrollments")
    public Result getMyEnrollments(){
        return activitySignupService.getMyEnrollments();
    }
}
