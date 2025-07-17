package com.javawxy.backendstrayanimals.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.mapper.GroupActivityImageMapper;
import com.javawxy.backendstrayanimals.mapper.GroupActivityMapper;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.javawxy.backendstrayanimals.pojo.Image;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class GroupActivityServiceImpl extends ServiceImpl<GroupActivityMapper, GroupActivity> implements IGroupActivityService {

    @Autowired
    private GroupActivityMapper groupActivityMapper;
    @Autowired
    private GroupActivityImageMapper groupActivityImageMapper;
    @Autowired
    private ImageMapper imageMapper;

    @Override
    public List<GroupActivityVO> getAllWithTypeAndImages() {
        List<GroupActivityVO> list = groupActivityMapper.selectActivityWithType();
        for (GroupActivityVO vo : list) {
            List<Integer> imageIds = groupActivityImageMapper.selectImageIdsByActivityId(vo.getId());
            if (!imageIds.isEmpty()) {
                List<String> urls = imageMapper.selectBatchIds(imageIds)
                        .stream().map(Image::getImageUrl).collect(Collectors.toList());
                vo.setImageUrls(urls);
            }
        }
        return list;
    }
}
