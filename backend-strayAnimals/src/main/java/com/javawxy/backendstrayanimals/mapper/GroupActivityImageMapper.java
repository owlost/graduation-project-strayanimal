package com.javawxy.backendstrayanimals.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javawxy.backendstrayanimals.pojo.GroupActivityImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface GroupActivityImageMapper extends BaseMapper<GroupActivityImage> {
    @Select("SELECT image_id FROM group_activity_image WHERE activity_id = #{activityId}")
    List<Integer> selectImageIdsByActivityId(Integer activityId);
}