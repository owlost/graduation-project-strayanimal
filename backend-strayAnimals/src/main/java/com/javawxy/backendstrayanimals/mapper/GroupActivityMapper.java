package com.javawxy.backendstrayanimals.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;

import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface GroupActivityMapper extends BaseMapper<GroupActivity> {
    List<GroupActivityVO> selectActivityWithType(@Param("keyword") String keyword, @Param("typeId") Integer typeId);
    GroupActivityVO selectActivityWithTypeById(@Param("id") Integer id);
    List<GroupActivityVO> selectActivityWithTypeByIds(
            @Param("keyword") String keyword,
            @Param("typeId") Integer typeId,
            @Param("ids") List<Integer> ids,
            @Param("orderByField") String orderByField);
}
