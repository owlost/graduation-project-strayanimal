package com.javawxy.backendstrayanimals.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;

import java.util.List;

public interface GroupActivityMapper extends BaseMapper<GroupActivity> {
    List<GroupActivityVO> selectActivityWithType();
}
