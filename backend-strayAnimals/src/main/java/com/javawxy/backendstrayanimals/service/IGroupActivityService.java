package com.javawxy.backendstrayanimals.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;

import java.util.List;

public interface IGroupActivityService extends IService<GroupActivity> {
    List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId);
    GroupActivityVO getByIdWithTypeAndImages(Integer id);
}
