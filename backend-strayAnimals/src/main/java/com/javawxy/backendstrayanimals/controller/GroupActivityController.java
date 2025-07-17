package com.javawxy.backendstrayanimals.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;
import com.javawxy.backendstrayanimals.pojo.GroupActivityImage;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.mapper.GroupActivityImageMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/group_activity")
public class GroupActivityController {
    @Autowired
    private IGroupActivityService groupActivityService;
    @Autowired
    private GroupActivityImageMapper groupActivityImageMapper;

    @GetMapping
    public Result viewAll(){
        List<GroupActivityVO> list = groupActivityService.getAllWithTypeAndImages();
        return Result.ok(list);
    }

    @PostMapping
    public Result add(@RequestBody GroupActivityVO vo){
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
        activity.setStatus(vo.getStatus());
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
    public Result update(@PathVariable Integer id, @RequestBody GroupActivityVO vo){
        GroupActivity activity = new GroupActivity();
        activity.setId(id);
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
        activity.setStatus(vo.getStatus());
        groupActivityService.updateById(activity);

        // 先删除旧关联
        groupActivityImageMapper.delete(
                new QueryWrapper<GroupActivityImage>().eq("activity_id", id)
        );
        // 再插入新关联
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
    public Result delete(@PathVariable Integer id){
        groupActivityService.removeById(id);
        groupActivityImageMapper.delete(
                new QueryWrapper<GroupActivityImage>().eq("activity_id", id)
        );
        return Result.ok();
    }
}