package com.javawxy.backendstrayanimals.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.mapper.VolunteerLogMapper;
import com.javawxy.backendstrayanimals.pojo.ActivityCheckIn;
import com.javawxy.backendstrayanimals.pojo.GroupActivity;
import com.javawxy.backendstrayanimals.pojo.VolunteerLog;
import com.javawxy.backendstrayanimals.service.IGroupActivityService;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("Activity Check-In Service Unit Tests")
@ExtendWith(MockitoExtension.class)
class ActivityCheckInServiceImplTest {

    // Mocks for all external dependencies
    @Mock
    private IGroupActivityService groupActivityService;
    @Mock
    private ActivitySignupMapper activitySignupMapper;
    @Mock
    private VolunteerLogMapper volunteerLogMapper;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private GeoOperations<String, String> geoOps;

    // The service under test, created as a spy
    private ActivityCheckInServiceImpl service;

    private static final Integer TEST_ACTIVITY_ID = 1;
    private static final Integer TEST_USER_ID = 1;

    // This setup is from your working test, it's correct.
    @BeforeEach
    void setUp() {
        service = Mockito.spy(new ActivityCheckInServiceImpl());

        ReflectionTestUtils.setField(service, "groupActivityService", groupActivityService);
        ReflectionTestUtils.setField(service, "activitySignupMapper", activitySignupMapper);
        ReflectionTestUtils.setField(service, "volunteerLogMapper", volunteerLogMapper);
        ReflectionTestUtils.setField(service, "stringRedisTemplate", stringRedisTemplate);

        lenient().when(stringRedisTemplate.opsForGeo()).thenReturn(geoOps);

        UserDTO user = new UserDTO();
        user.setId(TEST_USER_ID);
        user.setRole("VOLUNTEER");
        ThreadLocalUtil.saveUser(user);
    }

    @AfterEach
    void tearDown() {
        ThreadLocalUtil.deleteUser();
    }

    // --- Helper Method to reduce code duplication ---
    private GroupActivity createOngoingActivity() {
        GroupActivity activity = new GroupActivity();
        activity.setId(TEST_ACTIVITY_ID);
        activity.setTitle("Adoption Day");
        activity.setActivityTypeId(1);
        activity.setStartTime(LocalDateTime.now().minusHours(1));
        activity.setEndTime(LocalDateTime.now().plusHours(1));
        activity.setVolunteerHoursCredit(2);
        activity.setLatitude(31.23);
        activity.setLongitude(121.47);
        return activity;
    }

    // --- Test Cases ---

    @Test
    @DisplayName("✅ Success Path: Should allow a valid volunteer to check in successfully")
    void checkIn_success() {
        // Arrange
        GroupActivity ongoingActivity = createOngoingActivity();
        when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(ongoingActivity);
        when(activitySignupMapper.selectCount(any())).thenReturn(1L);
        doReturn(0L).when(service).count(any()); // Mock not checked in before
        doReturn(true).when(service).save(any(ActivityCheckIn.class)); // Mock save operation
        when(geoOps.distance(anyString(), anyString(), anyString()))
                .thenReturn(new Distance(0.1, Metrics.KILOMETERS));
        when(volunteerLogMapper.insert(any(VolunteerLog.class))).thenReturn(1);
        VolunteerLog existingLog = new VolunteerLog();
        existingLog.setAwardedHours(2.0);
        when(volunteerLogMapper.selectList(any())).thenReturn(Collections.singletonList(existingLog));

        // Act
        Result result = service.checkIn(TEST_ACTIVITY_ID, 31.2301, 121.4701);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getData()).isInstanceOf(Map.class);
        verify(service, times(1)).save(any(ActivityCheckIn.class));
        verify(volunteerLogMapper, times(1)).insert(any(VolunteerLog.class));
    }

    @Nested
    @DisplayName("Failure Paths")
    class FailureTests {

        @Test
        @DisplayName("Should fail if activity does not exist")
        void checkIn_failsWhenActivityNotFound() {
            // Arrange
            when(groupActivityService.getById(anyInt())).thenReturn(null);

            // Act
            Result result = service.checkIn(999, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("The activity does not exist");
        }

        @Test
        @DisplayName("Should fail if user has not signed up")
        void checkIn_failsWhenUserNotSignedUp() {
            // Arrange
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(createOngoingActivity());
            when(activitySignupMapper.selectCount(any())).thenReturn(0L); // User has not signed up

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("You have not signed up for this activity and cannot check in");
        }

        @Test
        @DisplayName("Should fail if activity has not started yet")
        void checkIn_failsWhenActivityNotStarted() {
            // Arrange
            GroupActivity futureActivity = createOngoingActivity();
            futureActivity.setStartTime(LocalDateTime.now().plusHours(1));
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(futureActivity);
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("not started yet and cannot be checked in");
        }

        @Test
        @DisplayName("Should fail if user has already checked in")
        void checkIn_failsWhenAlreadyCheckedIn() {
            // Arrange
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(createOngoingActivity());
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);
            doReturn(1L).when(service).count(any()); // User has already checked in

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("already checked in for this activity");
        }

        @Test
        @DisplayName("Should fail if activity has ended")
        void checkIn_failsWhenActivityEnded() {
            // Arrange
            GroupActivity endedActivity = createOngoingActivity();
            endedActivity.setEndTime(LocalDateTime.now().minusHours(1)); // 已结束
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(endedActivity);
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("has ended and cannot be checked in");
        }

        @Test
        @DisplayName("Should fail if user is not a volunteer")
        void checkIn_failsWhenUserNotVolunteer() {
            // Arrange - 修改用户角色为普通用户
            UserDTO regularUser = new UserDTO();
            regularUser.setId(TEST_USER_ID);
            regularUser.setRole("USER"); // 普通用户而非志愿者
            ThreadLocalUtil.saveUser(regularUser);

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("Only volunteer can check in");
        }

        @Test
        @DisplayName("Should fail if activity has no location information")
        void checkIn_failsWhenActivityHasNoLocation() {
            // Arrange
            GroupActivity activityWithoutLocation = createOngoingActivity();
            activityWithoutLocation.setLatitude(null);
            activityWithoutLocation.setLongitude(null);
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(activityWithoutLocation);
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);
            doReturn(0L).when(service).count(any());

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("no location information");
        }

        @Test
        @DisplayName("Should fail if user is too far from activity location")
        void checkIn_failsWhenTooFarFromLocation() {
            // Arrange
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(createOngoingActivity());
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);
            doReturn(0L).when(service).count(any());
            when(geoOps.distance(anyString(), anyString(), anyString()))
                    .thenReturn(new Distance(600, Metrics.KILOMETERS)); // 模拟600米距离（Redis默认以米为单位）

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.25, 121.50); // 远距离坐标

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).contains("too far from the activity location");
            assertThat(result.getErrorMsg()).contains("600 meters");
        }

        @Test
        @DisplayName("Should fail if Redis distance calculation fails")
        void checkIn_failsWhenDistanceCalculationFails() {
            // Arrange
            when(groupActivityService.getById(TEST_ACTIVITY_ID)).thenReturn(createOngoingActivity());
            when(activitySignupMapper.selectCount(any())).thenReturn(1L);
            doReturn(0L).when(service).count(any());
            when(geoOps.distance(anyString(), anyString(), anyString()))
                    .thenReturn(null); // 距离计算失败，返回null

            // Act
            Result result = service.checkIn(TEST_ACTIVITY_ID, 31.23, 121.47);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("Unable to verify location, please try again later");
        }
    }
}