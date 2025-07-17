package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.ActivityType;
import com.javawxy.backendstrayanimals.service.IActivityTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/activity_type")
public class ActivityTypeController {
    @Autowired
    private IActivityTypeService activityTypeService;

    @GetMapping
    public Result listAll() {
        List<ActivityType> list = activityTypeService.list();
        return Result.ok(list);
    }
}