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
        System.out.println("数据库中总共有" + list.size() + "个活动");
        
        // 过滤掉ActivityTypeId或经纬度为null的活动
        List<GroupActivity> validActivities = list.stream()
                .filter(activity -> activity.getActivityTypeId() != null)
                .filter(activity -> activity.getLongitude() != null && activity.getLatitude() != null)
                .collect(Collectors.toList());
        
        System.out.println("有效活动（ActivityTypeId和经纬度都不为null）：" + validActivities.size() + "个");
        
        // 打印无效活动的信息
        for(GroupActivity activity : list) {
            if(activity.getActivityTypeId() == null || activity.getLongitude() == null || activity.getLatitude() == null) {
                System.out.println("无效活动 - ID: " + activity.getId() + 
                    ", 标题: " + activity.getTitle() + 
                    ", 类型ID: " + activity.getActivityTypeId() + 
                    ", 经度: " + activity.getLongitude() + 
                    ", 纬度: " + activity.getLatitude());
            }
        }
        
        Map<Integer, List<GroupActivity>> collect = validActivities.stream()
                .collect(Collectors.groupingBy(GroupActivity::getActivityTypeId));
        
        for(Map.Entry<Integer, List<GroupActivity>> entry : collect.entrySet()){
            Integer typeId = entry.getKey();
            String key = GROUPACTIVITY_GEO_KEY + typeId;
            List<GroupActivity> value = entry.getValue();
            System.out.println("处理类型ID " + typeId + " 的活动，共 " + value.size() + " 个");
            
            ArrayList<RedisGeoCommands.GeoLocation<String>> locations
                    = new ArrayList<>(value.size());
            for(GroupActivity groupActivity : value){
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        groupActivity.getId().toString(),
                        new Point(groupActivity.getLongitude(), groupActivity.getLatitude())
                ));
                System.out.println("  活动ID: " + groupActivity.getId() + 
                    ", 经度: " + groupActivity.getLongitude() + 
                    ", 纬度: " + groupActivity.getLatitude());
            }
            //批量添加到redis
            stringRedisTemplate.opsForGeo().add(key, locations);
            System.out.println("已将类型ID " + typeId + " 的 " + locations.size() + " 个活动添加到Redis key: " + key);
        }
    }
}
