package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.mapper.ActivityTypeMapper;
import com.javawxy.backendstrayanimals.mapper.GroupActivityMapper;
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

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.javawxy.backendstrayanimals.utils.Constants.GROUPACTIVITY_GEO_KEY;

@Slf4j
@Service
public class GroupActivityServiceImpl extends ServiceImpl<GroupActivityMapper, GroupActivity>
        implements IGroupActivityService {

    @Autowired
    private GroupActivityMapper groupActivityMapper;
    @Autowired
    private ActivityTypeMapper activityTypeMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude,
            Double latitude, String sortBy) {
        // Whether use location to search nearest   
        // If no longitude and latitude, or sort by latest, use normal search
        if (longitude == null || latitude == null || "latest".equals(sortBy)) {
            // Mapper search - already sorted by create_time DESC
            return groupActivityMapper.selectActivityWithType(keyword, typeId);
        }
        // Query from Redis by distance and return the activity ID together with the corresponding distance
        List<Integer> allIds = new ArrayList<>();
        Map<Integer, Distance> allDistanceMap = new HashMap<>();

        if (typeId != null) {
            // Query specified type of activities
            String key = GROUPACTIVITY_GEO_KEY + typeId;
            GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo().search(key,
                    GeoReference.fromCoordinate(longitude, latitude),
                    new Distance(500000000),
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
            // All type activities
            List<ActivityType> activityTypes = activityTypeMapper.selectList(null);
            for (ActivityType activityType : activityTypes) {
                String key = GROUPACTIVITY_GEO_KEY + activityType.getId();
                GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo().search(key,
                        GeoReference.fromCoordinate(longitude, latitude),
                        new Distance(50000000),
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
            }
        }

        // Sort all activities by distance
        allIds.sort((a, b) -> {
            double distanceA = allDistanceMap.get(a).getValue();
            double distanceB = allDistanceMap.get(b).getValue();
            return Double.compare(distanceA, distanceB);
        });


        // If no activities found, return empty list directly
        if (allIds.isEmpty()) {
            return new ArrayList<>();
        }

        // Prepare ordered string for database query in order
        String idStr = StrUtil.join(",", allIds);
        
        // Use Mapper join query to get complete VO data (including type name and image info), apply keyword/type filter as needed
        List<GroupActivityVO> result = groupActivityMapper.selectActivityWithTypeByIds(keyword, typeId, allIds, idStr);
        
        // Only need to set distance info
        for (GroupActivityVO vo : result) {
            vo.setDistance(Math.round(allDistanceMap.get(vo.getId()).getValue() * 100.0) / 100.0);
        }

        return result;
    }

    /**
     * for single activities
     * @param id
     * @return
     */
    @Override
    public GroupActivityVO getByIdWithTypeAndImages(Integer id) {
        return groupActivityMapper.selectActivityWithTypeById(id);
    }

    @Override
    public List<GroupActivityVO> getAllForAdmin(String keyword, Integer typeId) {
        // Admin query: Do not use Redis GEO, get all data directly from database (including image info)
        List<GroupActivityVO> allActivities = groupActivityMapper.selectActivityWithType(keyword, typeId);

        if (allActivities == null || allActivities.isEmpty()) {
            return new ArrayList<>();
        }

        // Sort by creation time descending (newest first), this makes more sense for admin
        allActivities.sort((a, b) -> {
            if (a.getId() != null && b.getId() != null) {
                return b.getId().compareTo(a.getId()); // Larger ID first (newest)
            }
            return 0;
        });

        log.info("Admin got activity list completed, returned {} activities", allActivities.size());
        return allActivities;
    }
}
