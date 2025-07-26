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

import java.math.BigDecimal;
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
    public List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude, Double latitude) {
        //要判断是否需要根据坐标查询
        //没传递经纬度就是不用
        //if (longitude == null || latitude == null) {
            List<GroupActivityVO> list = groupActivityMapper.selectActivityWithType(keyword, typeId);
            for (GroupActivityVO vo : list) {
                List<Integer> imageIds = groupActivityImageMapper.selectImageIdsByActivityId(vo.getId());
                if (imageIds != null && !imageIds.isEmpty()) {
                    // 将查询到的 imageIds 设置到 VO 中
                    vo.setImageIds(imageIds);

                    List<String> urls = imageMapper.selectBatchIds(imageIds)
                            .stream().map(Image::getImageUrl).collect(Collectors.toList());
                    vo.setImageUrls(urls);
                }
            }
            return list;
       // }

    }

    @Override
    public GroupActivityVO getByIdWithTypeAndImages(Integer id) {
        GroupActivityVO vo = groupActivityMapper.selectActivityWithTypeById(id);
        if (vo != null) {
            List<Integer> imageIds = groupActivityImageMapper.selectImageIdsByActivityId(vo.getId());
            if (imageIds != null && !imageIds.isEmpty()) {
                vo.setImageIds(imageIds);
                List<String> urls = imageMapper.selectBatchIds(imageIds)
                        .stream().map(Image::getImageUrl).collect(Collectors.toList());
                vo.setImageUrls(urls);
            }
        }
        return vo;
    }
}
