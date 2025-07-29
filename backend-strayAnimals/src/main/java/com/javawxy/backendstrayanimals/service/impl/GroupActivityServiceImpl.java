package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.mapper.GroupActivityImageMapper;
import com.javawxy.backendstrayanimals.mapper.GroupActivityMapper;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import net.bytebuddy.build.HashCodeAndEqualsPlugin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import com.javawxy.backendstrayanimals.pojo.Image;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.javawxy.backendstrayanimals.utils.Constants.GROUPACTIVITY_GEO_KEY;

@Slf4j
@Service
public class GroupActivityServiceImpl extends ServiceImpl<GroupActivityMapper, GroupActivity> implements IGroupActivityService {

    @Autowired
    private GroupActivityMapper groupActivityMapper;
    @Autowired
    private GroupActivityImageMapper groupActivityImageMapper;
    @Autowired
    private ImageMapper imageMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude, Double latitude) {
        //要判断是否需要根据坐标查询
        //没传递经纬度就是不用
        if (longitude == null || latitude == null) {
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
        }
        //从redis里面根据距离查询, 需要的结果是活动id和距离
        String key = GROUPACTIVITY_GEO_KEY + typeId;
        Double userLongitude = ThreadLocalUtil.getUser().getLastKnownLongitude();
        Double userLatitude = ThreadLocalUtil.getUser().getLastKnownLatitude();
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo().search(key,
                GeoReference.fromCoordinate(userLongitude, userLatitude),
                new Distance(5000),
                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance());
        if (results == null) {
            //没查到东西 空集合
            return null;
        }
        List<Integer> ids = new ArrayList<>();
        Map<Integer, Distance> distanceMap = new HashMap<>();
        //解析出id(在list里面已经排序好了!)
        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> resultLists = results.getContent();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> list : resultLists) {
            int groupActivityId = Integer.parseInt(list.getContent().getName());
            //use list store ids to ensure the ordered
            ids.add(groupActivityId);
            Distance distance = list.getDistance();
            distanceMap.put(groupActivityId, distance);
        }
        List<GroupActivity> orderedGroupActivity = new ArrayList<>();
        //准备有序的string, 为下面的数据库按序查询做准备
        String idStr = StrUtil.join(",", ids);
        List<GroupActivity> groupActivities = query().in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();
        for(GroupActivity gp : groupActivities){
            gp.setDistance(distanceMap.get(gp.getId()).getValue());
        }
        //return groupActivities;
        return null;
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
