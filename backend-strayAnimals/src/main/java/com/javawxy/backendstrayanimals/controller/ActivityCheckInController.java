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
     * Volunteer check-in
     */
    @PostMapping("/checkin/{activityId}")
    public Result checkIn(@PathVariable Integer activityId, @RequestBody CheckInRequest request) {
        return activityCheckInService.checkIn(activityId, request.getLatitude(), request.getLongitude());
    }
    
    /**
     * Check if user has already checked in
     */
    @GetMapping("/status/{activityId}")
    public Result getCheckInStatus(@PathVariable Integer activityId) {
        return activityCheckInService.getCheckInStatus(activityId);
    }

    public static class CheckInRequest {
        private Double latitude;
        private Double longitude;
        
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
    }
}
