package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.ActivityCheckIn;

public interface IActivityCheckInService extends IService<ActivityCheckIn> {
    
    Result checkIn(Integer activityId, Double userLatitude, Double userLongitude);
    
    /**
     * 获取用户签到状态
     */
    Result getCheckInStatus(Integer activityId);
    
}
