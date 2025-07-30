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
                          @RequestParam(required = false) Double latitude) {
        
        // 如果没有传递经纬度，尝试从用户数据库中获取
        if (longitude == null || latitude == null) {
            try {
                UserDTO currentUser = ThreadLocalUtil.getUser();
                if (currentUser != null) {
                    User user = userService.getById(currentUser.getId());
                    if (user != null && user.getLastKnownLatitude() != null && user.getLastKnownLongitude() != null) {
                        latitude = user.getLastKnownLatitude();
                        longitude = user.getLastKnownLongitude();
                        log.info("使用用户保存的位置：经度={}, 纬度={}", longitude, latitude);
                    }
                }
            } catch (Exception e) {
                log.warn("获取用户保存位置失败：{}", e.getMessage());
            }
        }
        
        List<GroupActivityVO> list = groupActivityService.getAllWithTypeAndImages(keyword, typeId, longitude, latitude);
        return Result.ok(list);
    }

    /**
     * 管理员专用接口：获取所有活动，不受地理位置限制
     */
    @GetMapping("/admin/all")
    public Result getAllForAdmin(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) Integer typeId,
                                @RequestParam(required = false) String sortBy,
                                @RequestParam(required = false) String sortOrder) {
        log.info("管理员获取所有活动列表，关键词：{}，类型ID：{}", keyword, typeId);
        List<GroupActivityVO> list = groupActivityService.getAllForAdmin(keyword, typeId, sortBy, sortOrder);
        return Result.ok(list);
    }

    @GetMapping("/{id}")
    public Result viewById(@PathVariable Integer id) {
        GroupActivityVO vo = groupActivityService.getByIdWithTypeAndImages(id);
        if (vo == null) {
            return Result.fail("活动不存在");
        }
        return Result.ok(vo);
    }

    private String determineStatus(LocalDateTime startTime, LocalDateTime endTime) {
        // 如果时间未设置，则默认为即将开始或草稿状态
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
        // 拷贝属性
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

        // 从ThreadLocal中获取当前登录用户的ID
        activity.setCreatorId(ThreadLocalUtil.getUser().getId());

        // 新增时，可用名额等于总名额
        activity.setAvailableSlots(vo.getTotalSlots());

        // 根据时间自动设置状态
        activity.setStatus(determineStatus(vo.getStartTime(), vo.getEndTime()));

        groupActivityService.save(activity);

        // 保存图片关联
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
        // 正确的更新逻辑：先查询出完整的实体，再修改需要更新的字段
        GroupActivity activityToUpdate = groupActivityService.getById(id);
        if (activityToUpdate == null) {
            return Result.fail("找不到要更新的活动");
        }

        // available_slots 的计算逻辑需要使用更新前的旧值
        int registeredCount = activityToUpdate.getTotalSlots() - activityToUpdate.getAvailableSlots();
        int newAvailableSlots = vo.getTotalSlots() - registeredCount;

        // 更新从VO传入的字段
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

        // 设置新计算出的 available_slots
        activityToUpdate.setAvailableSlots(newAvailableSlots > 0 ? newAvailableSlots : 0);

        // 根据时间自动设置状态
        activityToUpdate.setStatus(determineStatus(vo.getStartTime(), vo.getEndTime()));

        groupActivityService.updateById(activityToUpdate);

        // 更新图片关联：先删除旧关联，再插入新关联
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
        // 正确的删除顺序：先删除子表中的关联记录，再删除父表中的主记录

        // 1. 先删除 group_activity_image 表中所有与该活动关联的图片记录
        groupActivityImageMapper.delete(
                new QueryWrapper<GroupActivityImage>().eq("activity_id", id)
        );

        // 2. 然后再删除 group_activity 表中的活动主记录
        groupActivityService.removeById(id);

        return Result.ok();
    }
}