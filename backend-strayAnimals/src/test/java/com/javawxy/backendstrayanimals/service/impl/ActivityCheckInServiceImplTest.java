package com.javawxy.backendstrayanimals.service.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.mapper.VolunteerLogMapper;
import com.javawxy.backendstrayanimals.pojo.ActivityCheckIn;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.VolunteerLog;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityCheckInServiceImplTest {

    @Mock
    IGroupActivityService groupActivityService;
    @Mock
    ActivitySignupMapper activitySignupMapper;
    @Mock
    VolunteerLogMapper volunteerLogMapper;
    @Mock
    StringRedisTemplate stringRedisTemplate;
    @Mock
    GeoOperations<String, String> geoOps;

    ActivityCheckInServiceImpl service;

    @BeforeEach
    void setUp() {
        // Use spy to stub inherited ServiceImpl methods without real DB
        service = Mockito.spy(new ActivityCheckInServiceImpl());

        // Inject mocks into private fields
        ReflectionTestUtils.setField(service, "groupActivityService", groupActivityService);
        ReflectionTestUtils.setField(service, "activitySignupMapper", activitySignupMapper);
        ReflectionTestUtils.setField(service, "volunteerLogMapper", volunteerLogMapper);
        ReflectionTestUtils.setField(service, "stringRedisTemplate", stringRedisTemplate);

        // Mock Redis GEO operations (lenient because not all tests need them)
        Mockito.lenient().when(stringRedisTemplate.opsForGeo()).thenReturn(geoOps);
        // add/remove are voids; default do-nothing is fine
        Mockito.lenient().when(geoOps.distance(anyString(), anyString(), anyString()))
                .thenReturn(new Distance(0.1, Metrics.KILOMETERS));

        // Set a default logged-in volunteer user
        UserDTO u = new UserDTO();
        u.setId(1);
        u.setUsername("volunteer");
        u.setRole("VOLUNTEER");
        ThreadLocalUtil.saveUser(u);
    }

    @Test
    void checkIn_success() {
        Integer activityId = 10;

        // Mock activity exists and is ongoing
        GroupActivity activity = new GroupActivity();
        activity.setId(activityId);
        activity.setTitle("I love Corgi");
        activity.setActivityTypeId(2);
        activity.setStartTime(LocalDateTime.now().minusHours(1));
        activity.setEndTime(LocalDateTime.now().plusHours(1));
        activity.setLatitude(31.23);
        activity.setLongitude(121.47);
        activity.setVolunteerHoursCredit(2);
        when(groupActivityService.getById(activityId)).thenReturn(activity);

        // Mock user signed up
        when(activitySignupMapper.selectCount(any())).thenReturn(1L);

        // Not checked in before
        doReturn(0L).when(service).count(any());

        // Stub save to avoid touching BaseMapper
        doReturn(true).when(service).save(any(ActivityCheckIn.class));

        // Volunteer log insert OK and total hours calculation
        when(volunteerLogMapper.insert(any(VolunteerLog.class))).thenReturn(1);
        when(volunteerLogMapper.selectList(any())).thenReturn(
                Collections.singletonList(mockVolunteerLog(1, 2.0))
        );

        Result result = service.checkIn(activityId, 31.2301, 121.4701);

        assertNotNull(result);
        assertTrue(result.getSuccess());
        assertNull(result.getErrorMsg());
        // Basic data presence
        assertNotNull(result.getData());
    }

    @Test
    void getCheckInStatus_checkedIn_true() {
        Integer activityId = 10;

        ActivityCheckIn record = new ActivityCheckIn();
        record.setActivityId(activityId);
        record.setUserId(1);
        record.setCheckInTime(LocalDateTime.now());
        record.setNote("ok");

        // Stub getOne to bypass DB
        doReturn(record).when(service).getOne(any());

        Result result = service.getCheckInStatus(activityId);
        assertTrue(result.getSuccess());
        assertNotNull(result.getData());
    }

    private VolunteerLog mockVolunteerLog(int userId, double hours) {
        VolunteerLog v = new VolunteerLog();
        v.setUserId(userId);
        v.setAwardedHours(hours);
        v.setCreateTime(LocalDateTime.now());
        return v;
    }

    @AfterEach
    void tearDown() {
        ThreadLocalUtil.deleteUser();
    }
}