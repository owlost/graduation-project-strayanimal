package com.javawxy.backendstrayanimals;

import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.javawxy.backendstrayanimals.utils.Constants.GROUPACTIVITY_GEO_KEY;

@SpringBootTest
public class ApplicationTests {
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private IGroupActivityService groupActivityService;

    @Test
    void testSaveActivityData2Redis(){
        List<GroupActivity> list = groupActivityService.list();
        Map<Integer, List<GroupActivity>> collect = list.stream().collect(Collectors.groupingBy(GroupActivity::getActivityTypeId));
        for(Map.Entry<Integer, List<GroupActivity>> entry :  collect.entrySet()){
            Integer typeId = entry.getKey();
            String key = GROUPACTIVITY_GEO_KEY  + typeId;
            List<GroupActivity> value = entry.getValue();
            ArrayList<RedisGeoCommands.GeoLocation<String>> locations
                    = new ArrayList<>(value.size());
            for(GroupActivity groupActivity : value){
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        groupActivity.getId().toString(),  //member
                        new Point(groupActivity.getLongitude(), groupActivity.getLatitude())
                ));
            }
            //batch add to redis
            stringRedisTemplate.opsForGeo().add(key, locations);
        }
    }
}
