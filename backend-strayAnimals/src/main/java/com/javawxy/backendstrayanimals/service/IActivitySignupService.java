package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.ActivitySignup;


public interface IActivitySignupService extends IService<ActivitySignup> {
    Result enrollActivity(Integer activityId);
    Result creatSignupItem(Integer activityId, Integer userId);
}
