package com.javawxy.backendstrayanimals.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;
import com.javawxy.backendstrayanimals.pojo.GroupActivityImage;
import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.mapper.GroupActivityImageMapper;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/group_activity")
public class GroupActivityController {
    @Autowired
    private IGroupActivityService groupActivityService;
    @Autowired
    private GroupActivityImageMapper groupActivityImageMapper;
    @Autowired
    private IUserService userService;

    @GetMapping
    public Result viewAll(@RequestParam(required = false) String keyword,
                          @RequestParam(required = false) Integer typeId,
                          @RequestParam(required = false) Double longitude,
                          @RequestParam(required = false) Double latitude,
                          @RequestParam(required = false) String sortBy) {
        
        // If no location passed, try to get from user database
        if (longitude == null || latitude == null) {
            try {
                UserDTO currentUser = ThreadLocalUtil.getUser();
                if (currentUser != null) {
                    User user = userService.getById(currentUser.getId());
                    if (user != null && user.getLastKnownLatitude() != null && user.getLastKnownLongitude() != null) {
                        latitude = user.getLastKnownLatitude();
                        longitude = user.getLastKnownLongitude();
                        log.info("Using user saved location: longitude={}, latitude={}", longitude, latitude);
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to get user saved location: {}", e.getMessage());
            }
        }
        
        List<GroupActivityVO> list = groupActivityService.getAllWithTypeAndImages(keyword, typeId, longitude, latitude, sortBy);
        return Result.ok(list);
    }

    /**
     * Admin only: Get all activities without location limit
     */
    @GetMapping("/admin/all")
    public Result getAllForAdmin(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) Integer typeId) {
        log.info("Admin getting all activities, keyword: {}, typeId: {}", keyword, typeId);
        List<GroupActivityVO> list = groupActivityService.getAllForAdmin(keyword, typeId);
        return Result.ok(list);
    }

    @GetMapping("/{id}")
    public Result viewById(@PathVariable Integer id) {
        GroupActivityVO vo = groupActivityService.getByIdWithTypeAndImages(id);
        if (vo == null) {
            return Result.fail("Activity not found");
        }
        return Result.ok(vo);
    }

    private String determineStatus(LocalDateTime startTime, LocalDateTime endTime) {
        // If time not set, default to upcoming or draft status
        if (startTime == null || endTime == null) {
            return "UPCOMING";
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(startTime)) {
            return "UPCOMING";
        } else if (now.isAfter(endTime)) {
            return "COMPLETED";
        } else {
            return "IN_PROGRESS";
        }
    }

    @PostMapping
    public Result add(@RequestBody GroupActivityVO vo) {
        GroupActivity activity = new GroupActivity();
        // Copy properties
        activity.setTitle(vo.getTitle());
        activity.setDescription(vo.getDescription());
        activity.setActivityTypeId(vo.getActivityTypeId());
        activity.setLocationText(vo.getLocationText());
        activity.setStartTime(vo.getStartTime());
        activity.setEndTime(vo.getEndTime());
        activity.setTotalSlots(vo.getTotalSlots());
        activity.setVolunteerHoursCredit(vo.getVolunteerHoursCredit());
        activity.setLongitude(vo.getLongitude());
        activity.setLatitude(vo.getLatitude());

        // Get current logged user ID from ThreadLocal
        activity.setCreatorId(ThreadLocalUtil.getUser().getId());

        // When creating, available slots equal total slots
        activity.setAvailableSlots(vo.getTotalSlots());

        // Auto set status based on time
        activity.setStatus(determineStatus(vo.getStartTime(), vo.getEndTime()));

        groupActivityService.save(activity);

        // Save image links
        if (vo.getImageIds() != null && !vo.getImageIds().isEmpty()) {
            for (Integer imageId : vo.getImageIds()) {
                GroupActivityImage gai = new GroupActivityImage();
                gai.setActivityId(activity.getId());
                gai.setImageId(imageId);
                groupActivityImageMapper.insert(gai);
            }
        }
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result update(@PathVariable Integer id, @RequestBody GroupActivityVO vo) {
        // Correct update logic: first get full entity, then update needed fields
        GroupActivity activityToUpdate = groupActivityService.getById(id);
        if (activityToUpdate == null) {
            return Result.fail("Cannot find activity to update");
        }

        // Available slots calculation needs old value before update
        int registeredCount = activityToUpdate.getTotalSlots() - activityToUpdate.getAvailableSlots();
        int newAvailableSlots = vo.getTotalSlots() - registeredCount;

        // Update fields from VO
        activityToUpdate.setTitle(vo.getTitle());
        activityToUpdate.setDescription(vo.getDescription());
        activityToUpdate.setActivityTypeId(vo.getActivityTypeId());
        activityToUpdate.setLocationText(vo.getLocationText());
        activityToUpdate.setStartTime(vo.getStartTime());
        activityToUpdate.setEndTime(vo.getEndTime());
        activityToUpdate.setTotalSlots(vo.getTotalSlots());
        activityToUpdate.setVolunteerHoursCredit(vo.getVolunteerHoursCredit());
        activityToUpdate.setLongitude(vo.getLongitude());
        activityToUpdate.setLatitude(vo.getLatitude());

        // Set newly calculated available slots
        activityToUpdate.setAvailableSlots(newAvailableSlots > 0 ? newAvailableSlots : 0);

        // Auto set status based on time
        activityToUpdate.setStatus(determineStatus(vo.getStartTime(), vo.getEndTime()));

        groupActivityService.updateById(activityToUpdate);

        // Update image links: first delete old links, then insert new ones
        groupActivityImageMapper.delete(
                new QueryWrapper<GroupActivityImage>().eq("activity_id", id)
        );
        if (vo.getImageIds() != null && !vo.getImageIds().isEmpty()) {
            for (Integer imageId : vo.getImageIds()) {
                GroupActivityImage gai = new GroupActivityImage();
                gai.setActivityId(id);
                gai.setImageId(imageId);
                groupActivityImageMapper.insert(gai);
            }
        }
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id) {
        // Correct delete order: first delete child table links, then parent table record

        // 1. First delete all image records linked to this activity in group_activity_image table
        groupActivityImageMapper.delete(
                new QueryWrapper<GroupActivityImage>().eq("activity_id", id)
        );

        // 2. Then delete the main activity record in group_activity table
        groupActivityService.removeById(id);

        return Result.ok();
    }
}