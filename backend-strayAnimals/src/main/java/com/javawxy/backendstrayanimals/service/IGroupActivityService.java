package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;

import java.math.BigDecimal;
import java.util.List;

public interface IGroupActivityService extends IService<GroupActivity> {
    List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude, Double latitude);
    GroupActivityVO getByIdWithTypeAndImages(Integer id);

    /**
     * 管理员专用：获取所有活动，不受地理位置限制
     */
    List<GroupActivityVO> getAllForAdmin(String keyword, Integer typeId, String sortBy, String sortOrder);
}
