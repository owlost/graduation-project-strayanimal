package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.ActivityCheckIn;

public interface IActivityCheckInService extends IService<ActivityCheckIn> {
    
    /**
     * 志愿者签到
     * @param activityId 活动ID
     * @param userLatitude 用户纬度
     * @param userLongitude 用户经度
     * @return 签到结果
     */
    Result checkIn(Integer activityId, Double userLatitude, Double userLongitude);
    
    /**
     * 获取用户签到状态
     * @param activityId 活动ID
     * @return 签到状态信息
     */
    Result getCheckInStatus(Integer activityId);
    
    /**
     * 获取用户已签到（已完成）的活动列表
     * @return 已完成的活动列表
     */
    Result getMyCheckedInActivities();
}
