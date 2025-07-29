package com.javawxy.backendstrayanimals.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.javawxy.backendstrayanimals.dto.LoginDTO;
import com.javawxy.backendstrayanimals.dto.Result;
import com.javawxy.backendstrayanimals.dto.UserDTO;
import com.javawxy.backendstrayanimals.mapper.UserMapper;
import com.javawxy.backendstrayanimals.pojo.User;
import com.javawxy.backendstrayanimals.service.IUserService;
import com.javawxy.backendstrayanimals.utils.RegexEditor;
import com.javawxy.backendstrayanimals.utils.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static com.javawxy.backendstrayanimals.utils.Constants.*;
import static com.javawxy.backendstrayanimals.utils.Constants.LOGIN_USER_KEY;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private UserMapper userMapper;

    /**
     * send code
     * @param phone
     * @return
     */
    @Override
    public Result sendCode(String phone) {
        if (phone == null || !phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        
        // 检查是否为测试手机号
        if (TEST_MODE && TEST_PHONE_NUMBERS.contains(phone)) {
            log.info("测试手机号 {} 请求验证码，返回固定测试码: {}", phone, TEST_CODE);
            stringRedisTemplate.opsForValue().set(LOGIN_CODE_PREFIX + phone, TEST_CODE, LOGIN_CODE_TIME, TimeUnit.MINUTES);
            return Result.ok(TEST_CODE);
        }
        
        Random random = new Random();
        int codeRandom = 100000 + random.nextInt(900000);
        String code = String.valueOf(codeRandom);

        //mock sending code
        log.debug("the code is: " + code);
// sava in redis and set an expired miniute.
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_PREFIX + phone, code, LOGIN_CODE_TIME, TimeUnit.MINUTES);
        return Result.ok(code);
    }

    /**
     * login
     * @param loginDTO
     * @return
     */
    @Override
    public Result login(LoginDTO loginDTO) {
        //      获取手机号
        String phone = loginDTO.getPhoneNumber();
        //校验手机号
        if (!phone.matches(RegexEditor.PHONE_REGEX)) {
            return Result.fail("Invalid UK phone number format. ");
        }
        
        // 测试模式或白名单手机号，跳过验证码校验
        boolean isTestPhone = TEST_MODE && TEST_PHONE_NUMBERS.contains(phone);
        if (!isTestPhone) {
            //判断验证码是否正确
            String redisCode = stringRedisTemplate.opsForValue().get(LOGIN_CODE_PREFIX + phone);
            if (loginDTO.getCode() == null ||redisCode == null || redisCode.isEmpty() || !redisCode.equals(loginDTO.getCode())) {
                return Result.fail("false code");
            }
        } else {
            log.info("测试手机号 {} 绕过验证码校验", phone);
            // 如果需要对 Redis 进行清理，可以在这里添加
        }
        
        //查询手机号在数据库中是否存在
        User user = query().eq("phone_number", phone).one();
        
        // ---- 【调试日志】 ----
        System.out.println("【调试日志 - login】: 从数据库查询到的原始User对象: " + user);
        // ---- 【调试日志结束】 ----

        if (user == null) {
//      如果user不存在就创建新用户,并且赋给user
            user = creatWithPhone(phone);
        }
        System.out.println("在loginImpl中打印获取到的user" + user);
//        把User转换成UserDTO
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        //保存用户到session(此时user中无论如何都有值)
        //session.setAttribute("user", userDTO);
//        保存用户信息到Redis中
//        1. 生成堆积token,作为登录令牌
//        String s = UUID.randomUUID().toString();
        String token = UUID.randomUUID().toString(true);
//        2. 将User对象转存为Hash 要把所有的值都放入Hash的话就一定要转为map!
//        这里用BeanUtil.beanToMap
        Map<String, Object> stringObjectMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create()
                        .setIgnoreNullValue(true)
                        .setIgnoreError(true)
                        .setFieldValueEditor((fieldName, fieldValue) -> {
                            return fieldValue == null ? "" : fieldValue.toString();
                        }));
//        3. 储存
        String tokenKey = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().putAll(tokenKey, stringObjectMap);
//        设置token有效期
        stringRedisTemplate.expire(tokenKey, LOGIN_USER_TTL, TimeUnit.MINUTES);
//        这里一定要返回token!!!!!!!!!!!!!!!!!!! --> gave fronted end to save in browser
        return Result.ok(token);
    }

    @Override
    public Result becomeVolunteer(String token) {
        // 1. 获取当前登录的用户ID
        UserDTO currentUserDTO = ThreadLocalUtil.getUser();
        if (currentUserDTO == null) {
            return Result.fail("用户未登录");
        }
        Integer userId = currentUserDTO.getId();

        // 2. 更新数据库
        boolean success = update().set("role", "VOLUNTEER").eq("id", userId).update();
        if (!success) {
            return Result.fail("更新数据库失败");
        }

        // 3. 更新Redis缓存
        String redisKey = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().put(redisKey, "role", "VOLUNTEER");

        // 4. 更新当前ThreadLocal中的信息，确保即时生效
        currentUserDTO.setRole("VOLUNTEER");
        ThreadLocalUtil.saveUser(currentUserDTO);

        return Result.ok("恭喜您，已成功成为志愿者！");
    }

    private User creatWithPhone(String phoneNumber) {
        User user = new User();
        user.setPhoneNumber(phoneNumber);
        user.setUsername("user" + RandomUtil.randomString(6));
        user.setRole("REGULAR_USER"); // 1. 与数据库的默认值保持一致
        save(user);
        return user;
    }


}
