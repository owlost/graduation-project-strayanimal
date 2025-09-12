package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;

import java.math.BigDecimal;
import java.util.List;

public interface IGroupActivityService extends IService<GroupActivity> {
    List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude, Double latitude, String sortBy);
    GroupActivityVO getByIdWithTypeAndImages(Integer id);

    /**
     * only for admin because no location limit
     */
    List<GroupActivityVO> getAllForAdmin(String keyword, Integer typeId);
}
