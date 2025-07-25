package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IActivitySignupService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
