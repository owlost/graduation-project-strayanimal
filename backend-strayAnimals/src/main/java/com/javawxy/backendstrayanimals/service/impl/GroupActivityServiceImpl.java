package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.mapper.ActivityTypeMapper;
import com.javawxy.backendstrayanimals.mapper.GroupActivityImageMapper;
import com.javawxy.backendstrayanimals.mapper.GroupActivityMapper;
import com.javawxy.backendstrayanimals.mapper.ImageMapper;
import com.javawxy.backendstrayanimals.pojo.ActivityType;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.GroupActivityVO;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import lombok.extern.slf4j.Slf4j;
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
    @Autowired
    private ActivityTypeMapper activityTypeMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude, Double latitude) {
        // 添加调试信息：打印数据库中的所有活动
        List<GroupActivity> allActivities = list();
        log.info("数据库中总共有{}个活动", allActivities.size());
        for (GroupActivity activity : allActivities) {
            log.info("活动ID: {}, 标题: {}, 类型ID: {}, 经度: {}, 纬度: {}",
                    activity.getId(), activity.getTitle(), activity.getActivityTypeId(),
                    activity.getLongitude(), activity.getLatitude());
        }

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
        List<Integer> allIds = new ArrayList<>();
        Map<Integer, Distance> allDistanceMap = new HashMap<>();

        if (typeId != null) {
            // 查询指定类型的活动
            String key = GROUPACTIVITY_GEO_KEY + typeId;
            GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo().search(key,
                    GeoReference.fromCoordinate(longitude, latitude),
                    new Distance(500),
                    RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance());
            if (results != null) {
                List<GeoResult<RedisGeoCommands.GeoLocation<String>>> resultLists = results.getContent();
                for (GeoResult<RedisGeoCommands.GeoLocation<String>> list : resultLists) {
                    int groupActivityId = Integer.parseInt(list.getContent().getName());
                    allIds.add(groupActivityId);
                    Distance distance = list.getDistance();
                    allDistanceMap.put(groupActivityId, distance);
                }
            }
        } else {
            // 查询所有类型的活动，需要遍历所有类型
            List<ActivityType> activityTypes = activityTypeMapper.selectList(null);
            log.info("总共有{}种活动类型", activityTypes.size());
            for (ActivityType activityType : activityTypes) {
                String key = GROUPACTIVITY_GEO_KEY + activityType.getId();
                log.info("查询Redis key: {}", key);
                GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo().search(key,
                        GeoReference.fromCoordinate(longitude, latitude),
                        new Distance(500),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance());
                if (results != null) {
                    List<GeoResult<RedisGeoCommands.GeoLocation<String>>> resultLists = results.getContent();
                    log.info("从Redis key {}找到{}个活动", key, resultLists.size());
                    for (GeoResult<RedisGeoCommands.GeoLocation<String>> list : resultLists) {
                        int groupActivityId = Integer.parseInt(list.getContent().getName());
                        allIds.add(groupActivityId);
                        Distance distance = list.getDistance();
                        allDistanceMap.put(groupActivityId, distance);
                        log.info("活动ID: {}, 距离: {}米", groupActivityId, distance.getValue());
                    }
                } else {
                    log.info("Redis key {}没有找到任何结果", key);
                }
            }
        }

        // 统一对所有活动按距离排序（从近到远）
        allIds.sort((a, b) -> {
            double distanceA = allDistanceMap.get(a).getValue();
            double distanceB = allDistanceMap.get(b).getValue();
            return Double.compare(distanceA, distanceB);
        });

        log.info("Redis查询完成，总共找到{}个活动: {}", allIds.size(), allIds);

        // 如果没有找到任何活动，直接返回空列表
        if (allIds.isEmpty()) {
            return new ArrayList<>();
        }

        //准备有序的string, 为下面的数据库按序查询做准备
        String idStr = StrUtil.join(",", allIds);
        List<GroupActivity> groupActivities = query().in("id", allIds).last("ORDER BY FIELD(id," + idStr + ")").list();

        // 将GroupActivity转换为GroupActivityVO并设置距离信息
        List<GroupActivityVO> result = new ArrayList<>();
        for(GroupActivity gp : groupActivities){
            GroupActivityVO vo = new GroupActivityVO();
            vo.setId(gp.getId());
            vo.setTitle(gp.getTitle());
            vo.setDescription(gp.getDescription());
            vo.setActivityTypeId(gp.getActivityTypeId());
            vo.setLocationText(gp.getLocationText());
            vo.setStartTime(gp.getStartTime());
            vo.setEndTime(gp.getEndTime());
            vo.setTotalSlots(gp.getTotalSlots());
            vo.setAvailableSlots(gp.getAvailableSlots());
            vo.setStatus(gp.getStatus());
            vo.setVolunteerHoursCredit(gp.getVolunteerHoursCredit());
            vo.setLongitude(gp.getLongitude());
            vo.setLatitude(gp.getLatitude());
            // 设置距离信息（转换为公里，保留两位小数）
            vo.setDistance(Math.round(allDistanceMap.get(gp.getId()).getValue() * 100.0) / 100.0);

            // 获取活动类型名称
            ActivityType activityType = activityTypeMapper.selectById(gp.getActivityTypeId());
            if (activityType != null) {
                vo.setActivityTypeName(activityType.getTypeName());
            }

            // 获取图片信息
            List<Integer> imageIds = groupActivityImageMapper.selectImageIdsByActivityId(vo.getId());
            if (imageIds != null && !imageIds.isEmpty()) {
                vo.setImageIds(imageIds);
                List<String> urls = imageMapper.selectBatchIds(imageIds)
                        .stream().map(Image::getImageUrl).collect(Collectors.toList());
                vo.setImageUrls(urls);
            }

            result.add(vo);
        }

        return result;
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

    @Override
    public List<GroupActivityVO> getAllForAdmin(String keyword, Integer typeId, String sortBy, String sortOrder) {
        log.info("管理员获取所有活动，不限制地理位置，关键词：{}，类型ID：{}", keyword, typeId);
        
        // 管理员查询：不使用Redis GEO，直接从数据库获取所有数据
        List<GroupActivityVO> allActivities = groupActivityMapper.selectActivityWithType(keyword, typeId);
        
        if (allActivities == null || allActivities.isEmpty()) {
            log.info("未找到符合条件的活动");
            return new ArrayList<>();
        }
        
        log.info("从数据库查询到 {} 个活动", allActivities.size());
        
        // 为每个活动设置图片信息
        for (GroupActivityVO vo : allActivities) {
            List<Integer> imageIds = groupActivityImageMapper.selectImageIdsByActivityId(vo.getId());
            if (imageIds != null && !imageIds.isEmpty()) {
                vo.setImageIds(imageIds);
                List<String> urls = imageMapper.selectList(null).stream()
                        .filter(img -> imageIds.contains(img.getId()))
                        .map(Image::getImageUrl)
                        .collect(Collectors.toList());
                vo.setImageUrls(urls);
            }
        }
        
        // 按创建时间倒序排序（最新的在前面），这对管理员更有意义
        allActivities.sort((a, b) -> {
            if (a.getId() != null && b.getId() != null) {
                return b.getId().compareTo(a.getId()); // ID大的在前（通常ID大表示更新创建）
            }
            return 0;
        });
        
        log.info("管理员获取活动列表完成，返回 {} 个活动", allActivities.size());
        return allActivities;
    }
}
