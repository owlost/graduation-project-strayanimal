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

    /**
     * get all  sorted by distance
     * @param keyword
     * @param typeId
     * @param longitude
     * @param latitude
     * @return
     */
    @Override
    public List<GroupActivityVO> getAllWithTypeAndImages(String keyword, Integer typeId, Double longitude,
            Double latitude, String sortBy) {
        // whether use location to search nearest   
        // if no longitude and latitude, or sort by latest, use normal search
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
            // all type activitise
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

        // sort all activities by distance
        allIds.sort((a, b) -> {
            double distanceA = allDistanceMap.get(a).getValue();
            double distanceB = allDistanceMap.get(b).getValue();
            return Double.compare(distanceA, distanceB);
        });


        // 如果没有找到任何活动，直接返回空列表
        if (allIds.isEmpty()) {
            return new ArrayList<>();
        }

        // 准备有序的string, 为下面的数据库按序查询做准备
        String idStr = StrUtil.join(",", allIds);
        
        // 使用 Mapper 联查获取完整的 VO 数据（包含类型名称和图片信息），并按需应用关键字/类型过滤
        List<GroupActivityVO> result = groupActivityMapper.selectActivityWithTypeByIds(keyword, typeId, allIds, idStr);
        
        // 只需要设置距离信息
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
        // 管理员查询：不使用Redis GEO，直接从数据库获取所有数据（包含图片信息）
        List<GroupActivityVO> allActivities = groupActivityMapper.selectActivityWithType(keyword, typeId);

        if (allActivities == null || allActivities.isEmpty()) {
            return new ArrayList<>();
        }

        // 按创建时间倒序排序（最新的在前面），这对管理员更有意义
        allActivities.sort((a, b) -> {
            if (a.getId() != null && b.getId() != null) {
                return b.getId().compareTo(a.getId()); // ID大的在前（newest）
            }
            return 0;
        });

        log.info("管理员获取活动列表完成，返回 {} 个活动", allActivities.size());
        return allActivities;
    }
}
