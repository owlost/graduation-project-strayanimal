package com.javawxy.backendstrayanimals.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;



import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.ActivitySignupMapper;
import com.javawxy.backendstrayanimals.mapper.UserMapper;
import com.javawxy.backendstrayanimals.mapper.VolunteerLogMapper;

import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.pojo.VolunteerLog;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import java.time.LocalDateTime;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

@DisplayName("User Service Unit Tests")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceImplTest {

    // Mocks for all external dependencies
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private UserMapper userMapper;
    @Mock
    private VolunteerLogMapper volunteerLogMapper;
    @Mock
    private ActivitySignupMapper activitySignupMapper;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private HashOperations<String, Object, Object> hashOperations;


    // The service under test
    private UserServiceImpl service;
    private UserServiceImpl serviceSpy;

    private static final String TEST_PHONE = "07123456789";
    private static final String INVALID_PHONE = "invalid";
    private static final String TEST_CODE = "123456";
    private static final Integer TEST_USER_ID = 1;
    private static final String TEST_TOKEN = "test-token-123";

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl();
        serviceSpy = Mockito.spy(service);

        // Inject dependencies using ReflectionTestUtils
        ReflectionTestUtils.setField(service, "stringRedisTemplate", stringRedisTemplate);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "volunteerLogMapper", volunteerLogMapper);
        ReflectionTestUtils.setField(service, "activitySignupMapper", activitySignupMapper);
        ReflectionTestUtils.setField(service, "baseMapper", userMapper);

        ReflectionTestUtils.setField(serviceSpy, "stringRedisTemplate", stringRedisTemplate);
        ReflectionTestUtils.setField(serviceSpy, "userMapper", userMapper);
        ReflectionTestUtils.setField(serviceSpy, "volunteerLogMapper", volunteerLogMapper);
        ReflectionTestUtils.setField(serviceSpy, "activitySignupMapper", activitySignupMapper);
        ReflectionTestUtils.setField(serviceSpy, "baseMapper", userMapper);

        // Setup common Redis operations
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(stringRedisTemplate.opsForHash()).thenReturn(hashOperations);
    }

    @AfterEach
    void tearDown() {
        ThreadLocalUtil.deleteUser();
    }

    // --- Helper Methods ---
    private User createTestUser() {
        User user = new User();
        user.setId(TEST_USER_ID);
        user.setPhoneNumber(TEST_PHONE);
        user.setUsername("testuser");
        user.setRole("REGULAR_USER");
        user.setRegistrationDate(LocalDateTime.now());
        user.setLastKnownLatitude(55.8642);
        user.setLastKnownLongitude(-4.2518);
        return user;
    }

    private UserDTO createTestUserDTO() {
        UserDTO userDTO = new UserDTO();
        userDTO.setId(TEST_USER_ID);
        userDTO.setUsername("testuser");
        userDTO.setRole("REGULAR_USER");
        return userDTO;
    }

    private LoginDTO createValidLoginDTO() {
        LoginDTO loginDTO = new LoginDTO();
        loginDTO.setPhoneNumber(TEST_PHONE);
        loginDTO.setCode(TEST_CODE);
        return loginDTO;
    }

    // --- Success Test Cases ---

    @Nested
    @DisplayName("Send Code Tests")
    class SendCodeTests {

        @Test
        @DisplayName("✅ Should send code successfully for valid phone number")
        void sendCode_success() {
            // Arrange
            doNothing().when(valueOperations).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));

            // Act
            Result result = service.sendCode(TEST_PHONE);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            assertThat(result.getData()).isNotNull();
            assertThat(result.getData().toString()).hasSize(6); // 6-digit code
            verify(valueOperations, times(1)).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        }

        @Test
        @DisplayName("Should fail for invalid phone number")
        void sendCode_failsForInvalidPhone() {
            // Act
            Result result = service.sendCode(INVALID_PHONE);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("Invalid UK phone number format. ");
            verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        }

        @Test
        @DisplayName("Should fail for null phone number")
        void sendCode_failsForNullPhone() {
            // Act
            Result result = service.sendCode(null);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("Invalid UK phone number format. ");
        }
    }

    @Nested
    @DisplayName("Login Tests")
    class LoginTests {

        @Test
        @DisplayName("✅ Should login successfully for existing user")
        @SuppressWarnings("unchecked")
        void login_successForExistingUser() {
            // Arrange
            LoginDTO loginDTO = createValidLoginDTO();
            User existingUser = createTestUser();
            
            when(valueOperations.get(anyString())).thenReturn(TEST_CODE);
            // 简化模拟，直接使用 userMapper
            when(userMapper.selectOne(any())).thenReturn(existingUser);
            doNothing().when(hashOperations).putAll(anyString(), anyMap());
            when(stringRedisTemplate.expire(anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

            // Act
            Result result = serviceSpy.login(loginDTO);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            assertThat(result.getData()).isNotNull();
            assertThat(result.getData().toString()).hasSize(32); // UUID without dashes
            verify(hashOperations, times(1)).putAll(anyString(), any(Map.class));
            verify(stringRedisTemplate, times(1)).expire(anyString(), anyLong(), any(TimeUnit.class));
        }

        @Test
        @DisplayName("✅ Should login and create new user for non-existing phone")
        void login_successForNewUser() {
            // Arrange
            LoginDTO loginDTO = createValidLoginDTO();
            
            when(valueOperations.get(anyString())).thenReturn(TEST_CODE);
            when(userMapper.selectOne(any())).thenReturn(null); // User doesn't exist
            
            // Mock the save operation for new user creation
            when(userMapper.insert(any(User.class))).thenReturn(1);
            doNothing().when(hashOperations).putAll(anyString(), anyMap());
            when(stringRedisTemplate.expire(anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

            // Act
            Result result = serviceSpy.login(loginDTO);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            assertThat(result.getData()).isNotNull();
            verify(userMapper, times(1)).insert(any(User.class));
        }

        @Test
        @DisplayName("Should fail for invalid phone number")
        void login_failsForInvalidPhone() {
            // Arrange
            LoginDTO loginDTO = new LoginDTO();
            loginDTO.setPhoneNumber(INVALID_PHONE);
            loginDTO.setCode(TEST_CODE);

            // Act
            Result result = service.login(loginDTO);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("Invalid UK phone number format. ");
        }

        @Test
        @DisplayName("Should fail for wrong verification code")
        void login_failsForWrongCode() {
            // Arrange
            LoginDTO loginDTO = createValidLoginDTO();
            loginDTO.setCode("wrong-code");
            when(valueOperations.get(anyString())).thenReturn(TEST_CODE);

            // Act
            Result result = service.login(loginDTO);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("false code");
        }

        @Test
        @DisplayName("Should fail for expired verification code")
        void login_failsForExpiredCode() {
            // Arrange
            LoginDTO loginDTO = createValidLoginDTO();
            when(valueOperations.get(anyString())).thenReturn(null); // Code expired

            // Act
            Result result = service.login(loginDTO);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("false code");
        }
    }

    @Nested
    @DisplayName("Become Volunteer Tests")
    class BecomeVolunteerTests {

        @Test
        @DisplayName("✅ Should successfully become volunteer")
        void becomeVolunteer_success() {
            // Arrange
            UserDTO currentUser = createTestUserDTO();
            ThreadLocalUtil.saveUser(currentUser);
            
            // 简化模拟，直接使用 userMapper 更新
            when(userMapper.update(any(), any())).thenReturn(1);
            doNothing().when(hashOperations).put(anyString(), eq("role"), eq("VOLUNTEER"));

            // Act
            Result result = serviceSpy.becomeVolunteer(TEST_TOKEN);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            assertThat(result.getData()).isEqualTo("恭喜您，已成功成为志愿者！");
            verify(hashOperations, times(1)).put(anyString(), eq("role"), eq("VOLUNTEER"));
            
            // Verify ThreadLocal is updated
            UserDTO updatedUser = ThreadLocalUtil.getUser();
            assertThat(updatedUser.getRole()).isEqualTo("VOLUNTEER");
        }

        @Test
        @DisplayName("Should fail when user not logged in")
        void becomeVolunteer_failsWhenNotLoggedIn() {
            // Arrange - No user in ThreadLocal
            ThreadLocalUtil.deleteUser();

            // Act
            Result result = service.becomeVolunteer(TEST_TOKEN);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("用户未登录");
        }

        @Test
        @DisplayName("Should fail when database update fails")
        void becomeVolunteer_failsWhenDatabaseUpdateFails() {
            // Arrange
            UserDTO currentUser = createTestUserDTO();
            ThreadLocalUtil.saveUser(currentUser);
            
            when(userMapper.update(any(), any())).thenReturn(0); // Database update fails

            // Act
            Result result = serviceSpy.becomeVolunteer(TEST_TOKEN);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("更新数据库失败");
        }
    }

    @Nested
    @DisplayName("Location Tests")
    class LocationTests {

        @Test
        @DisplayName("✅ Should get user location successfully")
        void getUserLocation_success() {
            // Arrange
            User user = createTestUser();
            when(serviceSpy.getById(TEST_USER_ID)).thenReturn(user);

            // Act
            Result result = serviceSpy.getUserLocation(TEST_USER_ID);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            
            @SuppressWarnings("unchecked")
            Map<String, Double> location = (Map<String, Double>) result.getData();
            assertThat(location.get("latitude")).isEqualTo(55.8642);
            assertThat(location.get("longitude")).isEqualTo(-4.2518);
        }

        @Test
        @DisplayName("Should fail when user has no location")
        void getUserLocation_failsWhenNoLocation() {
            // Arrange
            User user = createTestUser();
            user.setLastKnownLatitude(null);
            user.setLastKnownLongitude(null);
            when(serviceSpy.getById(TEST_USER_ID)).thenReturn(user);

            // Act
            Result result = serviceSpy.getUserLocation(TEST_USER_ID);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("用户暂无位置信息");
        }

        @Test
        @DisplayName("Should fail when user doesn't exist")
        void getUserLocation_failsWhenUserNotExists() {
            // Arrange
            when(serviceSpy.getById(TEST_USER_ID)).thenReturn(null);

            // Act
            Result result = serviceSpy.getUserLocation(TEST_USER_ID);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("用户不存在");
        }

        @Test
        @DisplayName("Should fail for invalid latitude")
        void updateLocation_failsForInvalidLatitude() {
            // Act
            Result result = service.updateLocation(TEST_USER_ID, 91.0, -4.0); // Invalid latitude

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("经纬度范围无效");
        }

        @Test
        @DisplayName("Should fail for invalid longitude")
        void updateLocation_failsForInvalidLongitude() {
            // Act
            Result result = service.updateLocation(TEST_USER_ID, 56.0, 181.0); // Invalid longitude

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("经纬度范围无效");
        }

        @Test
        @DisplayName("Should fail for null parameters")
        void updateLocation_failsForNullParameters() {
            // Act
            Result result = service.updateLocation(null, 56.0, -4.0);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("参数不能为空");
        }
    }

    @Nested
    @DisplayName("User Stats Tests")
    class UserStatsTests {

        @Test
        @DisplayName("✅ Should get user stats successfully")
        void getUserStats_success() {
            // Arrange
            List<VolunteerLog> volunteerLogs = new ArrayList<>();
            VolunteerLog log1 = new VolunteerLog();
            log1.setAwardedHours(2.5);
            VolunteerLog log2 = new VolunteerLog();
            log2.setAwardedHours(3.0);
            volunteerLogs.add(log1);
            volunteerLogs.add(log2);
            
            when(volunteerLogMapper.selectList(any())).thenReturn(volunteerLogs);
            when(activitySignupMapper.selectCount(any())).thenReturn(5L);

            // Act
            Result result = service.getUserStats(TEST_USER_ID);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            
            @SuppressWarnings("unchecked")
            Map<String, Object> stats = (Map<String, Object>) result.getData();
            assertThat(stats.get("volunteerHours")).isEqualTo(5.5); // 2.5 + 3.0
            assertThat(stats.get("activityCount")).isEqualTo(5L);
            assertThat(stats.get("rescueCount")).isEqualTo(0);
        }

        @Test
        @DisplayName("Should fail for null user ID")
        void getUserStats_failsForNullUserId() {
            // Act
            Result result = service.getUserStats(null);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("用户ID不能为空");
        }

        @Test
        @DisplayName("Should handle empty volunteer logs")
        void getUserStats_handlesEmptyLogs() {
            // Arrange
            when(volunteerLogMapper.selectList(any())).thenReturn(new ArrayList<>());
            when(activitySignupMapper.selectCount(any())).thenReturn(0L);

            // Act
            Result result = service.getUserStats(TEST_USER_ID);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getSuccess()).isTrue();
            
            @SuppressWarnings("unchecked")
            Map<String, Object> stats = (Map<String, Object>) result.getData();
            assertThat(stats.get("volunteerHours")).isEqualTo(0.0);
            assertThat(stats.get("activityCount")).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCaseTests {

        @Test
        @DisplayName("Should handle Redis operations failure in sendCode")
        void handlesRedisFailureInSendCode() {
            // Arrange
            when(stringRedisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis connection failed"));

            // Act & Assert - Should throw exception as Redis is critical for this operation
            Assertions.assertThrows(RuntimeException.class, () -> {
                service.sendCode(TEST_PHONE);
            });
        }

        @Test
        @DisplayName("Should handle Redis operations failure in login")
        void handlesRedisFailureInLogin() {
            // Arrange
            LoginDTO loginDTO = createValidLoginDTO();
            when(stringRedisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis connection failed"));

            // Act & Assert - Should throw exception as Redis is critical for verification
            Assertions.assertThrows(RuntimeException.class, () -> {
                service.login(loginDTO);
            });
        }

        @Test
        @DisplayName("Should handle database exception in getUserStats")
        void handlesDataBaseExceptionInGetUserStats() {
            // Arrange
            when(volunteerLogMapper.selectList(any()))
                .thenThrow(new RuntimeException("Database error"));

            // Act
            Result result = service.getUserStats(TEST_USER_ID);

            // Assert
            assertThat(result.getSuccess()).isFalse();
            assertThat(result.getErrorMsg()).isEqualTo("获取统计信息异常");
        }
    }
}
