package com.javawxy.backendstrayanimals.controller;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.service.IActivityCheckInService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/activity_checkin")
public class ActivityCheckInController {
    
    @Autowired
    private IActivityCheckInService activityCheckInService;
    
    /**
     * 志愿者签到
     * @param activityId 活动ID
     * @param request 签到请求（包含用户位置信息）
     * @return 签到结果
     */
    @PostMapping("/checkin/{activityId}")
    public Result checkIn(@PathVariable Integer activityId, @RequestBody CheckInRequest request) {
        log.info("用户签到请求：活动ID={}, 用户位置=({}, {})", activityId, request.getLatitude(), request.getLongitude());
        return activityCheckInService.checkIn(activityId, request.getLatitude(), request.getLongitude());
    }
    
    /**
     * 检查用户是否已签到
     * @param activityId 活动ID
     * @return 签到状态
     */
    @GetMapping("/status/{activityId}")
    public Result getCheckInStatus(@PathVariable Integer activityId) {
        return activityCheckInService.getCheckInStatus(activityId);
    }

    /**
     * 获取用户已签到（已完成）的活动列表
     * @return 已完成的活动列表
     */
    @GetMapping("/myCheckedInActivities")
    public Result getMyCheckedInActivities() {
        return activityCheckInService.getMyCheckedInActivities();
    }
    
    /**
     * 签到请求DTO
     */
    public static class CheckInRequest {
        private Double latitude;
        private Double longitude;
        
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
    }
}
